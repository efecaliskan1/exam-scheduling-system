package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;

import java.util.List;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.period;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** The four result views (FR7-FR10). */
public final class ScheduleViewServiceTest {

    private ScheduleViewServiceTest() {
    }

    public static void run() {
        ScheduleViewService views = new ScheduleViewService();
        Classroom r60 = room("R4", 60);
        Classroom r30 = room("R3", 30);
        Course big = course("CE201", "S", 85);
        Course small = course("MATH", "M", 10);
        ExamPeriod p = period(2, 2);
        Schedule s = new Schedule();
        s.addExam(new Exam(big, day(4), slot(1), List.of(
                new RoomAssignment(r60, big.getStudents().subList(0, 60)),
                new RoomAssignment(r30, big.getStudents().subList(60, 85)))));
        s.addExam(new Exam(small, day(5), slot(2), List.of(new RoomAssignment(r30, small.getStudents()))));

        test("student view shows the student's own room (FR7)", () -> {
            var first = views.getStudentSchedule(s, big.getStudents().get(0));
            var last = views.getStudentSchedule(s, big.getStudents().get(84));
            assertEquals("R4", first.get(0).classroom(), "first student");
            assertEquals("R3", last.get(0).classroom(), "last student");
        });

        test("course view: per-room counts sum to 85 (FR8)", () -> {
            var v = views.getCourseExam(s, big).orElseThrow();
            assertEquals(2, v.rooms().size(), "two rooms");
            assertEquals(85, v.rooms().get(0).studentCount() + v.rooms().get(1).studentCount(), "sum");
        });

        test("classroom view lists every exam in the room, free slots optional (FR9)", () -> {
            assertEquals(2, views.getClassroomSchedule(s, r30, p, false).size(), "R3 used twice");
            assertEquals(4, views.getClassroomSchedule(s, r30, p, true).size(), "2 days x 2 slots");
        });

        test("day view groups by slot and shows empty slots (FR10)", () -> {
            var rows = views.getDaySchedule(s, day(4), p);
            assertEquals(2, rows.size(), "two slots");
            assertEquals("CE201", rows.get(0).courseCode(), "slot 1");
            assertEquals(List.of("R4", "R3"), rows.get(0).classrooms(), "rooms in assignment order");
            assertTrue(rows.get(1).isFree(), "slot 2 free");
        });
    }
}
