package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamDay;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;
import examscheduler.domain.TimeSlot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Optional exam-day balancing (FR31, design P7 7.5). Starting from a validated schedule, it moves
 * one course exam at a time from a busy day to a lighter day, keeping a move only if the copy
 * passes full validation and the daily spread (max - min exams per day) strictly decreases.
 * The input schedule is never modified; on deadline the last validated best is returned.
 */
public final class ScheduleBalancer {

    private final ConstraintChecker checker;
    private final ClassroomAssigner assigner;

    public ScheduleBalancer(ConstraintChecker checker, ClassroomAssigner assigner) {
        this.checker = checker;
        this.assigner = assigner;
    }

    /** spread(S) = max examCount(d) - min examCount(d) over every selected day. */
    public static int dailySpread(Schedule schedule, ExamPeriod period) {
        int max = Integer.MIN_VALUE;
        int min = Integer.MAX_VALUE;
        for (ExamDay d : period.getDays()) {
            int c = schedule.examCount(d);
            max = Math.max(max, c);
            min = Math.min(min, c);
        }
        return period.getDays().isEmpty() ? 0 : max - min;
    }

    /** The assigner must already be prepared with the same classrooms. */
    public Schedule improve(Schedule valid, List<Course> courses, List<Classroom> classrooms,
                            ExamPeriod period, long deadline) {
        Schedule best = valid;
        while (!expired(deadline) && dailySpread(best, period) > 0) {
            Optional<Schedule> next = firstStrictImprovement(best, courses, classrooms, period, deadline);
            if (next.isEmpty()) {
                break;
            }
            best = next.get();
        }
        return best;
    }

    private Optional<Schedule> firstStrictImprovement(Schedule best, List<Course> courses,
                                                      List<Classroom> classrooms, ExamPeriod period,
                                                      long deadline) {
        int bestSpread = dailySpread(best, period);
        List<ExamDay> descending = daysByCount(best, period, true);
        List<ExamDay> ascending = daysByCount(best, period, false);

        for (ExamDay source : descending) {
            for (ExamDay target : ascending) {
                if (best.examCount(source) <= best.examCount(target)) {
                    continue;
                }
                for (Exam exam : examsOn(best, source)) {
                    Course course = exam.getCourse();
                    Schedule work = best.copy(); // never mutate best
                    work.removeExam(course);
                    for (TimeSlot slot : period.getSlots()) {
                        if (expired(deadline)) {
                            return Optional.empty();
                        }
                        if (!checker.canPlace(course, target, slot, work, period)) {
                            continue;
                        }
                        Optional<List<RoomAssignment>> rooms = assigner.tryAssign(course, target, slot, work);
                        if (rooms.isEmpty()) {
                            continue;
                        }
                        work.addExam(new Exam(course, target, slot, rooms.get()));
                        if (expired(deadline)) {
                            return Optional.empty();
                        }
                        if (checker.validate(work, courses, classrooms, period)
                                && dailySpread(work, period) < bestSpread) {
                            if (expired(deadline)) {
                                return Optional.empty(); // late move is not committed
                            }
                            return Optional.of(work);
                        }
                        work.removeExam(course);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static List<ExamDay> daysByCount(Schedule s, ExamPeriod period, boolean descending) {
        Comparator<ExamDay> byCount = Comparator.comparingInt(s::examCount);
        if (descending) {
            byCount = byCount.reversed();
        }
        List<ExamDay> days = new ArrayList<>(period.getDays());
        days.sort(byCount.thenComparing(ExamDay::getDate));
        return days;
    }

    private static List<Exam> examsOn(Schedule s, ExamDay day) {
        List<Exam> list = new ArrayList<>();
        for (Exam e : s.getExams()) {
            if (e.getDay().equals(day)) {
                list.add(e);
            }
        }
        list.sort(Comparator.comparing(e -> e.getCourse().getCode()));
        return list;
    }

    private static boolean expired(long deadline) {
        return System.nanoTime() - deadline >= 0;
    }
}
