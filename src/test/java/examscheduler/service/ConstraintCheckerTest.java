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

import java.util.List;

import static examscheduler.TestSupport.assertFalse;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.period;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.s;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** canPlace() and validate() examples from Design Document 2.4 (FR20-FR27). */
public final class ConstraintCheckerTest {

    private ConstraintCheckerTest() {
    }

    private static Exam exam(Course c, ExamDay d, TimeSlot t, Classroom r) {
        return new Exam(c, d, t, List.of(new RoomAssignment(r, c.getStudents())));
    }

    public static void run() {
        ConstraintChecker checker = new ConstraintChecker();
        ExamPeriod p = period(2, 4); // Day 1 = 4 Jan, Day 2 = 5 Jan; S1-S4
        Student s1 = s("s1");
        Classroom r = room("R", 100);

        // canPlace table: existing exams of s1 -> new placement
        Object[][] cases = {
                {new int[][] {{4, 1}}, 4, 1, false, "same slot (FR25)"},
                {new int[][] {{4, 1}}, 4, 2, false, "consecutive (FR26)"},
                {new int[][] {{4, 1}}, 4, 3, true, "gap of one slot"},
                {new int[][] {{4, 1}, {4, 3}}, 4, 4, false, "third exam / consecutive (FR27)"},
                {new int[][] {{4, 4}}, 5, 1, true, "different days are not consecutive"},
        };
        for (Object[] c : cases) {
            test("canPlace: " + c[4], () -> {
                Schedule sch = new Schedule();
                int i = 0;
                for (int[] e : (int[][]) c[0]) {
                    sch.addExam(exam(course("E" + i++, s1), day(e[0]), slot(e[1]), r));
                }
                boolean actual = checker.canPlace(course("NEW", s1), day((Integer) c[1]), slot((Integer) c[2]), sch, p);
                assertTrue(actual == (Boolean) c[3], "expected " + c[3]);
            });
        }

        Classroom r40 = room("R40", 40);
        Course a = course("A", "a", 10);
        Course b = course("B", "b", 10);
        List<Course> both = List.of(a, b);
        List<Classroom> rooms = List.of(r40);

        test("validate: same room in S1 and S2, no shared students -> true", () -> {
            Schedule sch = new Schedule();
            sch.addExam(exam(a, day(4), slot(1), r40));
            sch.addExam(exam(b, day(4), slot(2), r40));
            assertTrue(checker.validate(sch, both, rooms, p), "valid");
        });

        test("validate: one room holds 41 students -> false (FR23)", () -> {
            Course big = course("BIG", "x", 41);
            Schedule sch = new Schedule();
            sch.addExam(exam(big, day(4), slot(1), r40));
            assertFalse(checker.validate(sch, List.of(big), rooms, p), "over capacity");
        });

        test("validate: two exams use the same room in one slot -> false (FR24)", () -> {
            Schedule sch = new Schedule();
            sch.addExam(exam(a, day(4), slot(1), r40));
            sch.addExam(exam(b, day(4), slot(1), r40));
            assertFalse(checker.validate(sch, both, rooms, p), "room clash");
        });

        test("validate: exam of a course that was not imported -> false (FR20)", () -> {
            Schedule sch = new Schedule();
            sch.addExam(exam(a, day(4), slot(1), r40));
            sch.addExam(exam(b, day(5), slot(1), r40));
            assertFalse(checker.validate(sch, List.of(a), rooms, p), "unimported course");
        });

        test("validate: missing course exam -> false (FR20)", () -> {
            Schedule sch = new Schedule();
            sch.addExam(exam(a, day(4), slot(1), r40));
            assertFalse(checker.validate(sch, both, rooms, p), "B has no exam");
        });

        test("validate: same classroom twice in one exam / empty assignment / missing student", () -> {
            Schedule twice = new Schedule();
            twice.addExam(new Exam(a, day(4), slot(1), List.of(
                    new RoomAssignment(r40, a.getStudents().subList(0, 5)),
                    new RoomAssignment(r40, a.getStudents().subList(5, 10)))));
            assertFalse(checker.validate(twice, List.of(a), rooms, p), "room twice");

            Schedule empty = new Schedule();
            empty.addExam(new Exam(a, day(4), slot(1), List.of(
                    new RoomAssignment(r40, a.getStudents()), new RoomAssignment(room("R2", 5), List.of()))));
            assertFalse(checker.validate(empty, List.of(a), List.of(r40, room("R2", 5)), p), "empty assignment");

            Schedule missing = new Schedule();
            missing.addExam(new Exam(a, day(4), slot(1), List.of(new RoomAssignment(r40, a.getStudents().subList(0, 9)))));
            assertFalse(checker.validate(missing, List.of(a), rooms, p), "student without seat");
        });

        test("validate: student rules on a complete schedule (FR25-FR27)", () -> {
            Student x = s("x");
            Course c1 = course("C1", x);
            Course c2 = course("C2", x);
            Course c3 = course("C3", x);
            Schedule consecutive = new Schedule();
            consecutive.addExam(exam(c1, day(4), slot(1), r40));
            consecutive.addExam(exam(c2, day(4), slot(2), room("R2", 40)));
            assertFalse(checker.validate(consecutive, List.of(c1, c2), List.of(r40, room("R2", 40)), p), "FR26");

            Schedule three = new Schedule();
            three.addExam(exam(c1, day(4), slot(1), r40));
            three.addExam(exam(c2, day(4), slot(3), r40));
            three.addExam(exam(c3, day(4), slot(4), room("R2", 40)));
            assertFalse(checker.validate(three, List.of(c1, c2, c3), List.of(r40, room("R2", 40)), p), "FR27");

            Schedule ok = new Schedule();
            ok.addExam(exam(c1, day(4), slot(4), r40));
            ok.addExam(exam(c2, day(5), slot(1), r40));
            assertTrue(checker.validate(ok, List.of(c1, c2), rooms, p), "last slot then next day first slot");
        });
    }
}
