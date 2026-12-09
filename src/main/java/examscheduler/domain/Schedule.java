package examscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All exams, at most one per course, with fast lookups by student/day and day/slot. */
public final class Schedule {

    private final Map<Course, Exam> exams = new LinkedHashMap<>();
    private final Map<Student, Map<ExamDay, List<Exam>>> byStudentDay = new HashMap<>();
    private final Map<ExamDay, Map<TimeSlot, List<Exam>>> byDaySlot = new HashMap<>();
    private final Map<ExamDay, Integer> countPerDay = new HashMap<>();

    public Schedule() {
    }

    /** Adds the exam of a course. One exam per course: adding a second one is an error. */
    public void addExam(Exam exam) {
        Course course = exam.getCourse();
        if (exams.containsKey(course)) {
            throw new IllegalStateException("Course " + course.getCode() + " already has an exam.");
        }
        exams.put(course, exam);
        for (RoomAssignment ra : exam.getRoomAssignments()) {
            for (Student s : ra.getStudents()) {
                byStudentDay.computeIfAbsent(s, k -> new HashMap<>())
                        .computeIfAbsent(exam.getDay(), k -> new ArrayList<>(2))
                        .add(exam);
            }
        }
        byDaySlot.computeIfAbsent(exam.getDay(), k -> new HashMap<>())
                .computeIfAbsent(exam.getSlot(), k -> new ArrayList<>())
                .add(exam);
        countPerDay.merge(exam.getDay(), 1, Integer::sum);
    }

    /** Removes the exam of the course; does nothing if there is none. */
    public void removeExam(Course course) {
        Exam exam = exams.remove(course);
        if (exam == null) {
            return;
        }
        for (RoomAssignment ra : exam.getRoomAssignments()) {
            for (Student s : ra.getStudents()) {
                Map<ExamDay, List<Exam>> perDay = byStudentDay.get(s);
                if (perDay != null) {
                    List<Exam> list = perDay.get(exam.getDay());
                    if (list != null) {
                        list.remove(exam);
                        if (list.isEmpty()) {
                            perDay.remove(exam.getDay());
                        }
                    }
                    if (perDay.isEmpty()) {
                        byStudentDay.remove(s);
                    }
                }
            }
        }
        Map<TimeSlot, List<Exam>> perSlot = byDaySlot.get(exam.getDay());
        if (perSlot != null) {
            List<Exam> list = perSlot.get(exam.getSlot());
            if (list != null) {
                list.remove(exam);
                if (list.isEmpty()) {
                    perSlot.remove(exam.getSlot());
                }
            }
        }
        countPerDay.merge(exam.getDay(), -1, (a, b) -> a + b == 0 ? null : a + b);
    }

    /** All exams, in the order they were added. */
    public List<Exam> getExams() {
        return List.copyOf(exams.values());
    }

    public Optional<Exam> examOf(Course course) {
        return Optional.ofNullable(exams.get(course));
    }

    /** Exams of the student on the given day, found through the room assignments. */
    public List<Exam> examsOf(Student student, ExamDay day) {
        Map<ExamDay, List<Exam>> perDay = byStudentDay.get(student);
        if (perDay == null) {
            return List.of();
        }
        List<Exam> list = perDay.get(day);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    /** All exams in the given day and slot. */
    public List<Exam> examsAt(ExamDay day, TimeSlot slot) {
        Map<TimeSlot, List<Exam>> perSlot = byDaySlot.get(day);
        if (perSlot == null) {
            return List.of();
        }
        List<Exam> list = perSlot.get(slot);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    /** Number of course exams on the day (a split exam counts once). */
    public int examCount(ExamDay day) {
        return countPerDay.getOrDefault(day, 0);
    }

    public int size() {
        return exams.size();
    }

    /** A separate copy: changing it never changes this schedule. */
    public Schedule copy() {
        Schedule copy = new Schedule();
        for (Exam e : exams.values()) {
            List<RoomAssignment> ras = new ArrayList<>();
            for (RoomAssignment ra : e.getRoomAssignments()) {
                ras.add(new RoomAssignment(ra.getClassroom(), ra.getStudents()));
            }
            copy.addExam(new Exam(e.getCourse(), e.getDay(), e.getSlot(), ras));
        }
        return copy;
    }
}
