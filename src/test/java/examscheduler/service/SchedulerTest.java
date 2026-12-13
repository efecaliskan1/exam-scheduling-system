package examscheduler.service;

import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamDay;
import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.domain.TimeSlot;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertFalse;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.s;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** Scheduling algorithm (Design 6; FR18, FR20, FR25-FR30). */
public final class SchedulerTest {

    private SchedulerTest() {
    }

    private static Scheduler scheduler() {
        return new Scheduler(new ConstraintChecker(), new ClassroomAssigner());
    }

    private static ExamSession session(List<Course> courses, int rooms, int capacity, int days, int slots) {
        ExamSession session = new ExamSession();
        session.setCourses(courses);
        List<examscheduler.domain.Classroom> list = new java.util.ArrayList<>();
        for (int i = 1; i <= rooms; i++) {
            list.add(room("R" + i, capacity));
        }
        session.setClassrooms(list);
        for (int d = 0; d < days; d++) {
            session.addDay(day(4 + d));
        }
        for (int t = 1; t <= slots; t++) {
            session.addSlot(slot(t));
        }
        return session;
    }

    public static void run() {
        Student s1 = s("s1");
        Student s2 = s("s2");
        Student s3 = s("s3");
        Student s4 = s("s4");
        Course a = course("A", s1, s2);
        Course b = course("B", s2, s3);
        Course c = course("C", s3);
        Course d = course("D", s4);

        test("worked example (Design 6.8): valid, balanced 2/2", () -> {
            ExamSession session = session(List.of(a, b, c, d), 2, 2, 2, 3);
            ScheduleResult r = scheduler().generate(session);
            assertTrue(r.isSuccess(), r.getErrorMessage());
            Schedule sch = r.getSchedule().orElseThrow();
            assertEquals(4, sch.size(), "all courses placed");
            assertEquals(2, sch.examCount(day(4)), "day 1");
            assertEquals(2, sch.examCount(day(5)), "day 2");
            assertTrue(session.getSchedule().isPresent(), "published to session");
            assertTrue(new ConstraintChecker().validate(sch, session.getCourses(), session.getClassrooms(),
                    session.getPeriod()), "validated");
        });

        test("conflict degree counts courses sharing a student", () -> {
            Map<Course, Integer> deg = Scheduler.computeConflictDegrees(List.of(a, b, c, d));
            assertEquals(1, deg.get(a), "A-B");
            assertEquals(2, deg.get(b), "B-A, B-C");
            assertEquals(0, deg.get(d), "D alone");
        });

        test("missing input: no search, exact message (FR18, P7-T01/T02)", () -> {
            ExamSession noDays = session(List.of(a), 1, 10, 0, 2);
            ScheduleResult r = scheduler().generate(noDays);
            assertEquals(ScheduleResult.MISSING_INPUT, r.getErrorMessage(), "message");
            assertTrue(r.getSchedule().isEmpty(), "no schedule");
            assertEquals(ScheduleResult.MISSING_INPUT, scheduler().generate(new ExamSession()).getErrorMessage(), "empty");
        });

        test("course larger than all rooms together (P7-T07)", () -> {
            ExamSession session = session(List.of(course("BIG", "x", 181)), 3, 60, 5, 4);
            ScheduleResult r = scheduler().generate(session);
            assertEquals(ScheduleResult.CAPACITY_SHORTAGE, r.getErrorMessage(), "message");
        });

        test("dead end when the period is too small (P7-T09)", () -> {
            Student x = s("x");
            // three courses share x; one day with three slots allows at most two (S1, S3)
            ExamSession session = session(List.of(course("P", x), course("Q", x), course("R", x)), 1, 10, 1, 3);
            ScheduleResult r = scheduler().generate(session);
            assertEquals(ScheduleResult.DEAD_END, r.getErrorMessage(), "message");
            assertTrue(session.getSchedule().isEmpty(), "nothing published");
        });

        test("timeout returns no partial schedule (P7-T10)", () -> {
            ExamSession session = session(List.of(a, b, c, d), 2, 2, 2, 3);
            Scheduler instant = new Scheduler(new ConstraintChecker(), new ClassroomAssigner(), 0, 0);
            ScheduleResult r = instant.generate(session);
            assertEquals(ScheduleResult.TIMEOUT, r.getErrorMessage(), "message");
            assertTrue(r.getSchedule().isEmpty(), "no schedule");
        });

        test("a new generation clears the old schedule first (FR19)", () -> {
            ExamSession session = session(List.of(a, b, c, d), 2, 2, 2, 3);
            assertTrue(scheduler().generate(session).isSuccess(), "first run");
            session.setClassrooms(List.of(room("Tiny", 1)));
            assertTrue(session.getSchedule().isEmpty(), "import clears schedule");
        });

        test("backtracking finds the only arrangement", () -> {
            // x takes P,Q; y takes Q,R; z takes R,P: a triangle needs three different slot positions
            // per day or different days. With 1 day and 5 slots: S1, S3, S5.
            Student x = s("x");
            Student y = s("y");
            Student z = s("z");
            ExamSession session = session(List.of(course("P", x, z), course("Q", x, y), course("R", y, z)), 1, 10, 1, 5);
            ScheduleResult r = scheduler().generate(session);
            // each student has 2 exams on that day; allowed (max two) if not consecutive
            assertTrue(r.isSuccess(), r.getErrorMessage());
            for (Exam e : r.getSchedule().orElseThrow().getExams()) {
                int pos = session.getPeriod().indexOf(e.getSlot());
                assertTrue(pos % 2 == 0, "slots S1/S3/S5 only, got " + e.getSlot());
            }
        });

        test("sample data: 10 days x 4 slots solved within the NFR7 budget", () -> {
            FileImporter fi = new FileImporter();
            ExamSession session = new ExamSession();
            session.setCourses(fi.importCourses(java.nio.file.Path.of("sample-data/sampleData_AllAttendanceLists.csv"))
                    .getData().orElseThrow());
            session.setClassrooms(fi.importClassrooms(
                    java.nio.file.Path.of("sample-data/sampleData_AllClassroomsAndTheirCapacities.csv")).getData().orElseThrow());
            for (int dd = 0; dd < 10; dd++) {
                session.addDay(day(4 + dd));
            }
            for (int t = 1; t <= 4; t++) {
                session.addSlot(slot(t));
            }
            long start = System.nanoTime();
            ScheduleResult r = scheduler().generate(session);
            long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            assertTrue(r.isSuccess(), r.getErrorMessage());
            assertTrue(ms < 9000, "algorithm finished in " + ms + " ms");
            for (ExamDay dd : session.getPeriod().getDays()) {
                assertEquals(2, r.getSchedule().orElseThrow().examCount(dd), "two exams on " + dd);
            }
            System.out.println("        (sample data, 10 days: " + ms + " ms)");
        });

        test("candidate order prefers the emptiest day", () -> {
            ExamSession session = session(List.of(course("A1", "a", 1), course("B1", "b", 1)), 1, 10, 2, 1);
            Schedule sch = scheduler().generate(session).getSchedule().orElseThrow();
            assertEquals(1, sch.examCount(day(4)), "day 1");
            assertEquals(1, sch.examCount(day(5)), "day 2");
            TimeSlot only = slot(1);
            assertFalse(sch.examsAt(day(4), only).isEmpty(), "uses the slot");
        });
    }
}
