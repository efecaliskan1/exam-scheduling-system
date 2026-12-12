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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Holds the scheduling rules (design P6). Stateless; never changes the Schedule.
 * canPlace() checks the student rules before a course is placed (FR25-FR27);
 * validate() checks a complete schedule against FR20-FR27 and is the final gate (FR28).
 */
public final class ConstraintChecker {

    public static final int MAX_EXAMS_PER_DAY = 2;

    /** Student rules for placing the course at (day, slot) given the exams already in the schedule. */
    public boolean canPlace(Course course, ExamDay day, TimeSlot slot, Schedule schedule, ExamPeriod period) {
        for (Student student : course.getStudents()) {
            List<Exam> exams = schedule.examsOf(student, day);
            if (exams.size() >= MAX_EXAMS_PER_DAY) {
                return false; // FR27
            }
            for (Exam e : exams) {
                if (e.getSlot().equals(slot)) {
                    return false; // FR25
                }
                if (period.areConsecutive(e.getSlot(), slot)) {
                    return false; // FR26 (same day only)
                }
            }
        }
        return true;
    }

    /** Full check of a complete schedule. Returns true only if every mandatory rule holds. */
    public boolean validate(Schedule schedule, List<Course> courses, List<Classroom> classrooms, ExamPeriod period) {
        Map<String, Course> acceptedCourses = new HashMap<>();
        for (Course c : courses) {
            acceptedCourses.put(c.getCode(), c);
        }
        Map<String, Classroom> acceptedRooms = new HashMap<>();
        for (Classroom r : classrooms) {
            acceptedRooms.put(r.getName(), r);
        }
        Set<ExamDay> days = new HashSet<>(period.getDays());
        Set<TimeSlot> slots = new HashSet<>(period.getSlots());

        // 1. Completeness (FR20)
        List<Exam> exams = schedule.getExams();
        Set<String> examined = new HashSet<>();
        for (Exam exam : exams) {
            Course accepted = acceptedCourses.get(exam.getCourse().getCode());
            if (accepted == null || !sameStudents(accepted, exam.getCourse())) {
                return false; // not an imported course
            }
            if (!days.contains(exam.getDay()) || !slots.contains(exam.getSlot())) {
                return false;
            }
            if (!examined.add(accepted.getCode())) {
                return false; // two exams for one course
            }
        }
        if (examined.size() != acceptedCourses.size()) {
            return false;
        }

        // 2. Seats and classrooms (FR21-FR24)
        Map<ExamDay, Map<TimeSlot, Set<Classroom>>> roomsInSlot = new HashMap<>();
        for (Exam exam : exams) {
            if (exam.getRoomAssignments().isEmpty()) {
                return false;
            }
            Set<Classroom> used = new HashSet<>();
            List<Student> seated = new ArrayList<>();
            for (RoomAssignment ra : exam.getRoomAssignments()) {
                if (ra.getStudents().isEmpty()) {
                    return false; // empty assignment
                }
                Classroom accepted = acceptedRooms.get(ra.getClassroom().getName());
                if (accepted == null || accepted.getCapacity() != ra.getClassroom().getCapacity()) {
                    return false; // not an imported room
                }
                if (!used.add(accepted)) {
                    return false; // room twice in one exam
                }
                if (ra.getStudents().size() > accepted.getCapacity()) {
                    return false; // FR23
                }
                seated.addAll(ra.getStudents());
                Set<Classroom> slotRooms = roomsInSlot
                        .computeIfAbsent(exam.getDay(), k -> new HashMap<>())
                        .computeIfAbsent(exam.getSlot(), k -> new HashSet<>());
                if (!slotRooms.add(accepted)) {
                    return false; // FR24: room used by two exams in one slot
                }
            }
            Set<Student> seatedSet = new HashSet<>(seated);
            if (seatedSet.size() != seated.size()) {
                return false; // FR21: a student seated twice
            }
            if (!seatedSet.equals(new HashSet<>(exam.getCourse().getStudents()))) {
                return false; // FR21, FR22: missing or extra students
            }
        }

        // 3. Student rules (FR25-FR27), rebuilt from the room assignments
        Map<Student, Map<ExamDay, List<TimeSlot>>> studentDays = new HashMap<>();
        for (Exam exam : exams) {
            for (RoomAssignment ra : exam.getRoomAssignments()) {
                for (Student s : ra.getStudents()) {
                    studentDays.computeIfAbsent(s, k -> new HashMap<>())
                            .computeIfAbsent(exam.getDay(), k -> new ArrayList<>())
                            .add(exam.getSlot());
                }
            }
        }
        for (Map<ExamDay, List<TimeSlot>> perDay : studentDays.values()) {
            for (List<TimeSlot> daySlots : perDay.values()) {
                if (daySlots.size() > MAX_EXAMS_PER_DAY) {
                    return false; // FR27
                }
                for (int i = 0; i < daySlots.size(); i++) {
                    for (int j = i + 1; j < daySlots.size(); j++) {
                        TimeSlot a = daySlots.get(i);
                        TimeSlot b = daySlots.get(j);
                        if (a.equals(b)) {
                            return false; // FR25
                        }
                        if (period.areConsecutive(a, b)) {
                            return false; // FR26
                        }
                    }
                }
            }
        }
        return true;
    }

    private static boolean sameStudents(Course a, Course b) {
        return a == b || new HashSet<>(a.getStudents()).equals(new HashSet<>(b.getStudents()));
    }
}
