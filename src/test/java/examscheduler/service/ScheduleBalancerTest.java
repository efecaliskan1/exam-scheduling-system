package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertFalse;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.period;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.test;

/** No-solution results and optional balancing (Design 7; FR18, FR29-FR31; P7-T01..T19). */
public final class ScheduleBalancerTest {

    private ScheduleBalancerTest() {
    }

    public static void run() {
        ConstraintChecker checker = new ConstraintChecker();

        test("ScheduleResult: failure never carries a schedule", () -> {
            ScheduleResult f = ScheduleResult.failure(ScheduleResult.DEAD_END);
            assertFalse(f.isSuccess(), "failure");
            assertTrue(f.getSchedule().isEmpty(), "no partial schedule");
            assertTrue(f.suggestsPeriodExtension(), "FR30 suggestion");
            assertFalse(ScheduleResult.failure(ScheduleResult.CAPACITY_SHORTAGE).suggestsPeriodExtension(),
                    "adding days does not add seats");
            assertEquals("", ScheduleResult.success(new Schedule()).getErrorMessage(), "empty message on success");
        });

        test("dailySpread counts empty days too", () -> {
            ExamPeriod p = period(3, 4);
            Schedule s = new Schedule();
            Course c = course("A", "a", 3);
            s.addExam(new Exam(c, day(4), examscheduler.TestSupport.slot(1),
                    List.of(new RoomAssignment(room("R", 10), c.getStudents()))));
            assertEquals(1, ScheduleBalancer.dailySpread(s, p), "1 - 0");
        });

        test("[4,1,1] disjoint courses are balanced to spread 0 (P7-T11)", () -> {
            ExamPeriod p = period(3, 4);
            List<Classroom> rooms = List.of(room("R1", 10), room("R2", 10));
            ClassroomAssigner assigner = new ClassroomAssigner();
            assigner.prepare(rooms);
            List<Course> courses = new ArrayList<>();
            Schedule start = new Schedule();
            int[][] placement = {{4, 1}, {4, 2}, {4, 3}, {4, 4}, {5, 1}, {6, 1}};
            for (int i = 0; i < placement.length; i++) {
                Course c = course("C" + i, "c" + i + "_", 5);
                courses.add(c);
                start.addExam(new Exam(c, day(placement[i][0]), examscheduler.TestSupport.slot(placement[i][1]),
                        List.of(new RoomAssignment(rooms.get(0), c.getStudents()))));
            }
            assertTrue(checker.validate(start, courses, rooms, p), "start is valid");
            assertEquals(3, ScheduleBalancer.dailySpread(start, p), "start spread");

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            Schedule best = new ScheduleBalancer(checker, assigner).improve(start, courses, rooms, p, deadline);
            assertEquals(0, ScheduleBalancer.dailySpread(best, p), "balanced");
            assertTrue(checker.validate(best, courses, rooms, p), "result validated");
            assertEquals(3, ScheduleBalancer.dailySpread(start, p), "input schedule not modified");
        });

        test("expired deadline returns the validated input (P7-T13)", () -> {
            ExamPeriod p = period(2, 4);
            List<Classroom> rooms = List.of(room("R1", 10));
            ClassroomAssigner assigner = new ClassroomAssigner();
            assigner.prepare(rooms);
            Course c1 = course("A", "a", 5);
            Course c2 = course("B", "b", 5);
            Schedule s = new Schedule();
            s.addExam(new Exam(c1, day(4), examscheduler.TestSupport.slot(1), List.of(new RoomAssignment(rooms.get(0), c1.getStudents()))));
            s.addExam(new Exam(c2, day(4), examscheduler.TestSupport.slot(3), List.of(new RoomAssignment(rooms.get(0), c2.getStudents()))));
            Schedule best = new ScheduleBalancer(checker, assigner)
                    .improve(s, List.of(c1, c2), rooms, p, System.nanoTime() - 1);
            assertTrue(best == s, "same validated schedule returned");
        });

        test("already balanced 2/1 schedule stays valid", () -> {
            // Every course shares student x: two exams per day max, never consecutive.
            ExamPeriod p = period(2, 3);
            List<Classroom> rooms = List.of(room("R1", 10));
            ClassroomAssigner assigner = new ClassroomAssigner();
            assigner.prepare(rooms);
            examscheduler.domain.Student x = examscheduler.TestSupport.s("x");
            Course c1 = course("A", x);
            Course c2 = course("B", x);
            Course c3 = course("C", x);
            Schedule s = new Schedule();
            s.addExam(new Exam(c1, day(4), examscheduler.TestSupport.slot(1), List.of(new RoomAssignment(rooms.get(0), List.of(x)))));
            s.addExam(new Exam(c2, day(4), examscheduler.TestSupport.slot(3), List.of(new RoomAssignment(rooms.get(0), List.of(x)))));
            s.addExam(new Exam(c3, day(5), examscheduler.TestSupport.slot(1), List.of(new RoomAssignment(rooms.get(0), List.of(x)))));
            List<Course> courses = List.of(c1, c2, c3);
            Schedule best = new ScheduleBalancer(checker, assigner)
                    .improve(s, courses, rooms, p, System.nanoTime() + TimeUnit.SECONDS.toNanos(2));
            assertTrue(checker.validate(best, courses, rooms, p), "still valid");
            assertEquals(1, ScheduleBalancer.dailySpread(best, p), "2/1 is already optimal");
        });

        test("all five failure messages and extension hints match P7", () -> {
            String[] messages = {
                    "Import both files and add at least one day and one slot.",
                    "A course exceeds total seating capacity.",
                    "No valid schedule could be found. Try adding exam days or time slots.",
                    "No schedule found within the time limit. Try adding exam days or time slots.",
                    "A valid schedule could not be created."
            };
            String[] codes = {ScheduleResult.MISSING_INPUT, ScheduleResult.CAPACITY_SHORTAGE,
                    ScheduleResult.DEAD_END, ScheduleResult.TIMEOUT, ScheduleResult.VALIDATION_FAILED};
            for (int i = 0; i < codes.length; i++) {
                ScheduleResult result = ScheduleResult.failure(codes[i]);
                assertFalse(result.isSuccess(), "failure " + i);
                assertTrue(result.getSchedule().isEmpty(), "no partial schedule " + i);
                assertEquals(messages[i], result.getErrorMessage(), "message " + i);
                assertEquals(i == 2 || i == 3, result.suggestsPeriodExtension(), "hint " + i);
            }
        });

        test("balancing rejects an improving move blocked by consecutive slots (FR26)", () -> {
            ExamPeriod p = period(2, 3);
            List<Classroom> rooms = List.of(room("R1", 10), room("R2", 10));
            ClassroomAssigner assigner = new ClassroomAssigner();
            assigner.prepare(rooms);
            var x = examscheduler.TestSupport.s("x");
            var y = examscheduler.TestSupport.s("y");
            var z = examscheduler.TestSupport.s("z");
            Course a = course("A", x), b = course("B", y), c = course("C", z);
            Course d = course("D", x, y, z);
            List<Course> courses = List.of(a, b, c, d);
            Schedule start = new Schedule();
            for (int i = 0; i < 3; i++) {
                Course source = courses.get(i);
                start.addExam(new Exam(source, day(4), examscheduler.TestSupport.slot(i + 1),
                        List.of(new RoomAssignment(rooms.get(0), source.getStudents()))));
            }
            start.addExam(new Exam(d, day(5), examscheduler.TestSupport.slot(2),
                    List.of(new RoomAssignment(rooms.get(0), d.getStudents()))));
            assertTrue(checker.validate(start, courses, rooms, p), "valid start");
            assertEquals(2, ScheduleBalancer.dailySpread(start, p), "3/1 could improve numerically");
            Schedule best = new ScheduleBalancer(checker, assigner).improve(start, courses, rooms, p,
                    System.nanoTime() + TimeUnit.SECONDS.toNanos(2));
            assertEquals(2, ScheduleBalancer.dailySpread(best, p), "all target slots conflict");
            assertTrue(checker.validate(best, courses, rooms, p), "mandatory rules remain valid");
            for (Course source : List.of(a, b, c)) {
                assertEquals(day(4), best.examOf(source).orElseThrow().getDay(), "no illegal move");
            }
        });

        test("strict improvement can stop at a local optimum [3,3,1,1]", () -> {
            ExamPeriod p = period(4, 3);
            List<Classroom> rooms = List.of(room("R1", 10));
            ClassroomAssigner assigner = new ClassroomAssigner();
            assigner.prepare(rooms);
            List<Course> courses = new ArrayList<>();
            Schedule start = new Schedule();
            int[] counts = {3, 3, 1, 1};
            for (int d = 0; d < counts.length; d++) {
                for (int t = 1; t <= counts[d]; t++) {
                    String id = "C" + d + "_" + t;
                    Course c = course(id, id + "_", 1);
                    courses.add(c);
                    start.addExam(new Exam(c, day(4 + d), examscheduler.TestSupport.slot(t),
                            List.of(new RoomAssignment(rooms.get(0), c.getStudents()))));
                }
            }
            assertTrue(checker.validate(start, courses, rooms, p), "valid start");
            Schedule best = new ScheduleBalancer(checker, assigner).improve(start, courses, rooms, p,
                    System.nanoTime() + TimeUnit.SECONDS.toNanos(2));
            assertEquals(2, ScheduleBalancer.dailySpread(best, p), "neutral moves are not accepted");
            assertTrue(checker.validate(best, courses, rooms, p), "valid fallback");
            for (int d = 0; d < counts.length; d++) {
                assertEquals(counts[d], best.examCount(day(4 + d)), "day count unchanged");
            }
        });
    }
}
