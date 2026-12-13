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
import java.util.List;
import java.util.Optional;

/** Read-only queries behind the four result views (FR7-FR10). Never changes the schedule. */
public final class ScheduleViewService {

    /** One exam of a student, with the classroom where that student sits (FR7). */
    public record StudentExamRow(String courseCode, ExamDay day, TimeSlot slot, String classroom) { }

    /** Number of students seated in one classroom for a course exam (FR8). */
    public record RoomCount(String classroom, int studentCount, int capacity) { }

    /** The exam of one course: date, slot and per-room counts (FR8). */
    public record CourseExamView(String courseCode, ExamDay day, TimeSlot slot, List<RoomCount> rooms) { }

    /** One slot of a classroom; courseCode is null when the room is free (FR9). */
    public record ClassroomSlotRow(ExamDay day, TimeSlot slot, String courseCode, int studentCount) {
        public boolean isFree() {
            return courseCode == null;
        }
    }

    /** One course exam on a day; free slots have courseCode null (FR10). */
    public record DaySlotRow(TimeSlot slot, String courseCode, List<String> classrooms, int studentCount) {
        public boolean isFree() {
            return courseCode == null;
        }
    }

    private static final Comparator<Exam> BY_TIME = Comparator
            .comparing((Exam e) -> e.getDay().getDate())
            .thenComparing(e -> e.getSlot().getStart())
            .thenComparing(e -> e.getCourse().getCode());

    public List<StudentExamRow> getStudentSchedule(Schedule schedule, Student student) {
        List<Exam> exams = new ArrayList<>(schedule.getExams());
        exams.sort(BY_TIME);
        List<StudentExamRow> rows = new ArrayList<>();
        for (Exam e : exams) {
            for (RoomAssignment ra : e.getRoomAssignments()) {
                if (ra.getStudents().contains(student)) {
                    rows.add(new StudentExamRow(e.getCourse().getCode(), e.getDay(), e.getSlot(),
                            ra.getClassroom().getName()));
                    break;
                }
            }
        }
        return rows;
    }

    public Optional<CourseExamView> getCourseExam(Schedule schedule, Course course) {
        return schedule.examOf(course).map(e -> {
            List<RoomCount> rooms = new ArrayList<>();
            for (RoomAssignment ra : e.getRoomAssignments()) {
                rooms.add(new RoomCount(ra.getClassroom().getName(), ra.getStudents().size(),
                        ra.getClassroom().getCapacity()));
            }
            return new CourseExamView(course.getCode(), e.getDay(), e.getSlot(), rooms);
        });
    }

    /** Every slot of the period for the classroom; set includeFree=false to list exams only. */
    public List<ClassroomSlotRow> getClassroomSchedule(Schedule schedule, Classroom classroom,
                                                       ExamPeriod period, boolean includeFree) {
        List<ClassroomSlotRow> rows = new ArrayList<>();
        for (ExamDay day : period.getDays()) {
            for (TimeSlot slot : period.getSlots()) {
                ClassroomSlotRow row = new ClassroomSlotRow(day, slot, null, 0);
                for (Exam e : schedule.examsAt(day, slot)) {
                    for (RoomAssignment ra : e.getRoomAssignments()) {
                        if (ra.getClassroom().equals(classroom)) {
                            row = new ClassroomSlotRow(day, slot, e.getCourse().getCode(), ra.getStudents().size());
                        }
                    }
                }
                if (includeFree || !row.isFree()) {
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** Exams of the day grouped by slot in time order; empty slots appear as free rows. */
    public List<DaySlotRow> getDaySchedule(Schedule schedule, ExamDay day, ExamPeriod period) {
        List<DaySlotRow> rows = new ArrayList<>();
        for (TimeSlot slot : period.getSlots()) {
            List<Exam> exams = new ArrayList<>(schedule.examsAt(day, slot));
            exams.sort(Comparator.comparing(e -> e.getCourse().getCode()));
            if (exams.isEmpty()) {
                rows.add(new DaySlotRow(slot, null, List.of(), 0));
            }
            for (Exam e : exams) {
                List<String> rooms = new ArrayList<>();
                for (RoomAssignment ra : e.getRoomAssignments()) {
                    rooms.add(ra.getClassroom().getName());
                }
                rows.add(new DaySlotRow(slot, e.getCourse().getCode(), rooms, e.getCourse().getStudentCount()));
            }
        }
        return rows;
    }
}
