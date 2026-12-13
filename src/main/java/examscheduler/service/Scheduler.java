package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamDay;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.domain.TimeSlot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Decides the day and slot of every course exam (design P5; FR18, FR20, FR25-FR31, NFR7).
 *
 * <p>Search: backtracking with forward checking. At every step the course with the fewest
 * remaining candidates is placed next (MRV), ties broken by conflict degree, student count and
 * course code. Candidates are tried on the least-loaded day first, then by date and slot.
 * Student rules come from {@link ConstraintChecker}, rooms from {@link ClassroomAssigner}.
 */
public final class Scheduler {

    /** Search ends 8 s after Generate; the whole algorithm (incl. balancing) 9 s after. */
    public static final long DEFAULT_SEARCH_BUDGET_NANOS = TimeUnit.SECONDS.toNanos(8);
    public static final long DEFAULT_TOTAL_BUDGET_NANOS = TimeUnit.SECONDS.toNanos(9);

    enum SearchStatus { SOLVED, DEAD_END, TIMEOUT }

    private record Candidate(ExamDay day, TimeSlot slot, List<RoomAssignment> rooms) { }

    private final ConstraintChecker checker;
    private final ClassroomAssigner assigner;
    private final ScheduleBalancer balancer;
    private final long searchBudgetNanos;
    private final long totalBudgetNanos;

    private Map<Course, Integer> conflictDegree = Map.of();

    public Scheduler(ConstraintChecker checker, ClassroomAssigner assigner) {
        this(checker, assigner, DEFAULT_SEARCH_BUDGET_NANOS, DEFAULT_TOTAL_BUDGET_NANOS);
    }

    /** Custom time budgets, used by tests. */
    Scheduler(ConstraintChecker checker, ClassroomAssigner assigner, long searchBudgetNanos, long totalBudgetNanos) {
        this.checker = checker;
        this.assigner = assigner;
        this.balancer = new ScheduleBalancer(checker, assigner);
        this.searchBudgetNanos = searchBudgetNanos;
        this.totalBudgetNanos = totalBudgetNanos;
    }

    /**
     * Generates a schedule from the accepted session data. Publishes it with
     * {@link ExamSession#setSchedule} only after full validation.
     */
    public ScheduleResult generate(ExamSession session) {
        // 1. One monotonic start for the whole run
        long start = System.nanoTime();
        long searchDeadline = start + searchBudgetNanos;
        long totalDeadline = start + totalBudgetNanos;

        // Stable snapshot of the accepted inputs (the UI is locked during generation anyway)
        List<Course> courses = session.getCourses();
        List<Classroom> classrooms = session.getClassrooms();
        ExamPeriod period = session.getPeriod().copy();

        // 2. Preconditions (FR18)
        if (courses.isEmpty() || classrooms.isEmpty() || period.getDays().isEmpty() || period.getSlots().isEmpty()) {
            return ScheduleResult.failure(ScheduleResult.MISSING_INPUT);
        }

        // 3. Start of a new generation: the old schedule is cleared (FR19)
        session.clearSchedule();
        assigner.prepare(classrooms);
        for (Course c : courses) {
            if (c.getStudentCount() > assigner.getTotalCapacity()) {
                return ScheduleResult.failure(ScheduleResult.CAPACITY_SHORTAGE);
            }
        }
        conflictDegree = computeConflictDegrees(courses);

        // 4. Search
        Schedule schedule = new Schedule();
        SearchStatus status = search(schedule, sortedByCode(courses), period, searchDeadline);
        if (status == SearchStatus.TIMEOUT) {
            return ScheduleResult.failure(ScheduleResult.TIMEOUT); // local schedule discarded
        }
        if (status == SearchStatus.DEAD_END) {
            return ScheduleResult.failure(ScheduleResult.DEAD_END);
        }

        // 5. Final check (FR28), optional balancing (FR31), publish
        if (!checker.validate(schedule, courses, classrooms, period)) {
            return ScheduleResult.failure(ScheduleResult.VALIDATION_FAILED);
        }
        Schedule best = improveBalance(schedule, courses, classrooms, period, totalDeadline);
        session.setSchedule(best);
        return ScheduleResult.success(best);
    }

    SearchStatus search(Schedule schedule, List<Course> unplaced, ExamPeriod period, long deadline) {
        if (unplaced.isEmpty()) {
            return SearchStatus.SOLVED;
        }
        if (expired(deadline)) {
            return SearchStatus.TIMEOUT;
        }

        // 1. Candidates of every unplaced course; pick the hardest course (MRV)
        Course bestCourse = null;
        List<Candidate> bestList = null;
        for (Course course : unplaced) {
            List<Candidate> list = new ArrayList<>();
            for (ExamDay day : period.getDays()) {
                for (TimeSlot slot : period.getSlots()) {
                    if (expired(deadline)) {
                        return SearchStatus.TIMEOUT;
                    }
                    if (checker.canPlace(course, day, slot, schedule, period)) {
                        Optional<List<RoomAssignment>> rooms = assigner.tryAssign(course, day, slot, schedule);
                        rooms.ifPresent(r -> list.add(new Candidate(day, slot, r)));
                    }
                }
            }
            if (list.isEmpty()) {
                return SearchStatus.DEAD_END; // forward checking
            }
            if (bestCourse == null || isHarder(course, list, bestCourse, bestList)) {
                bestCourse = course;
                bestList = list;
            }
        }

        // 2. Try the candidates, emptiest day first
        bestList.sort(Comparator
                .comparingInt((Candidate c) -> schedule.examCount(c.day()))
                .thenComparing(c -> c.day().getDate())
                .thenComparing(c -> c.slot().getStart()));

        List<Course> rest = new ArrayList<>(unplaced);
        rest.remove(bestCourse);
        for (Candidate cand : bestList) {
            schedule.addExam(new Exam(bestCourse, cand.day(), cand.slot(), cand.rooms()));
            SearchStatus status = search(schedule, rest, period, deadline);
            if (status != SearchStatus.DEAD_END) {
                return status; // SOLVED, or TIMEOUT (caller discards the schedule)
            }
            schedule.removeExam(bestCourse); // backtrack
        }
        return SearchStatus.DEAD_END;
    }

    /** Fewest candidates, then highest conflict degree, then most students, then course code. */
    private boolean isHarder(Course a, List<Candidate> aList, Course b, List<Candidate> bList) {
        if (aList.size() != bList.size()) {
            return aList.size() < bList.size();
        }
        int da = conflictDegree.getOrDefault(a, 0);
        int db = conflictDegree.getOrDefault(b, 0);
        if (da != db) {
            return da > db;
        }
        if (a.getStudentCount() != b.getStudentCount()) {
            return a.getStudentCount() > b.getStudentCount();
        }
        return a.getCode().compareTo(b.getCode()) < 0;
    }

    /** FR31 (optional): delegates to the P7 balancing step; always returns a validated schedule. */
    private Schedule improveBalance(Schedule valid, List<Course> courses, List<Classroom> classrooms,
                                    ExamPeriod period, long deadline) {
        return balancer.improve(valid, courses, classrooms, period, deadline);
    }

    /** Number of other courses sharing at least one student with each course. */
    static Map<Course, Integer> computeConflictDegrees(List<Course> courses) {
        Map<Student, List<Course>> byStudent = new HashMap<>();
        for (Course c : courses) {
            for (Student s : c.getStudents()) {
                byStudent.computeIfAbsent(s, k -> new ArrayList<>()).add(c);
            }
        }
        Map<Course, Integer> degree = new HashMap<>();
        for (Course c : courses) {
            Set<Course> neighbours = new HashSet<>();
            for (Student s : c.getStudents()) {
                neighbours.addAll(byStudent.get(s));
            }
            neighbours.remove(c);
            degree.put(c, neighbours.size());
        }
        return degree;
    }

    private static List<Course> sortedByCode(List<Course> courses) {
        List<Course> list = new ArrayList<>(courses);
        list.sort(Comparator.comparing(Course::getCode));
        return list;
    }

    private static boolean expired(long deadline) {
        return System.nanoTime() - deadline >= 0;
    }
}
