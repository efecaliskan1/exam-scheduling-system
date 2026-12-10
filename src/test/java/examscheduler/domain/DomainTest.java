package examscheduler.domain;

import java.time.LocalTime;
import java.util.List;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertFalse;
import static examscheduler.TestSupport.assertThrows;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.s;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** Domain classes, ExamPeriod rules (FR17, FR26) and Schedule indexes/copy (Design 2.2). */
public final class DomainTest {

    private DomainTest() {
    }

    public static void run() {
        test("equality by id, code and name", () -> {
            assertEquals(s("S1"), s("S1"), "students");
            assertEquals(course("CE101"), course("CE101", s("X")), "courses compare by code");
            assertEquals(room("R1", 40), room("R1", 30), "rooms compare by name");
        });

        test("time slot end must be after start", () -> assertThrows(IllegalArgumentException.class,
                () -> new TimeSlot(LocalTime.of(10, 0), LocalTime.of(10, 0)), "equal start/end"));

        test("strict HH:mm parsing rejects 24:00 and malformed times", () -> {
            for (String bad : new String[] {"24:00", "9:00", "12:60", "12-00"}) {
                assertThrows(java.time.format.DateTimeParseException.class,
                        () -> LocalTime.parse(bad, TimeSlot.FORMAT), bad);
            }
            assertEquals(LocalTime.of(23, 59), LocalTime.parse("23:59", TimeSlot.FORMAT), "23:59 accepted");
        });

        test("period rejects duplicate dates and overlapping slots (FR17)", () -> {
            ExamPeriod p = new ExamPeriod();
            p.addDay(day(5));
            assertThrows(IllegalArgumentException.class, () -> p.addDay(day(5)), "duplicate date");
            p.addSlot(new TimeSlot(LocalTime.of(9, 0), LocalTime.of(10, 0)));
            assertThrows(IllegalArgumentException.class,
                    () -> p.addSlot(new TimeSlot(LocalTime.of(9, 30), LocalTime.of(10, 30))), "overlap");
            p.addSlot(new TimeSlot(LocalTime.of(10, 0), LocalTime.of(11, 0))); // adjacent is fine
            assertEquals(2, p.getSlots().size(), "slot count");
        });

        test("days and slots are kept sorted", () -> {
            ExamPeriod p = new ExamPeriod();
            p.addDay(day(9));
            p.addDay(day(4));
            p.addSlot(slot(3));
            p.addSlot(slot(1));
            assertEquals(day(4), p.getDays().get(0), "first day");
            assertEquals(slot(1), p.getSlots().get(0), "first slot");
        });

        test("areConsecutive uses slot positions (FR26)", () -> {
            ExamPeriod p = new ExamPeriod(List.of(day(4)), List.of(slot(1), slot(2), slot(3), slot(4)));
            assertTrue(p.areConsecutive(slot(1), slot(2)), "S1-S2");
            assertTrue(p.areConsecutive(slot(3), slot(2)), "S3-S2");
            assertFalse(p.areConsecutive(slot(1), slot(3)), "S1-S3");
            assertFalse(p.areConsecutive(slot(4), slot(1)), "last and first slot are not neighbours");
        });

        test("schedule indexes follow add/remove", () -> {
            Student a = s("A");
            Course c = course("C1", a);
            Schedule sch = new Schedule();
            Exam e = new Exam(c, day(4), slot(1), List.of(new RoomAssignment(room("R1", 10), List.of(a))));
            sch.addExam(e);
            assertEquals(1, sch.examsOf(a, day(4)).size(), "examsOf");
            assertEquals(1, sch.examsAt(day(4), slot(1)).size(), "examsAt");
            assertEquals(1, sch.examCount(day(4)), "examCount");
            assertThrows(IllegalStateException.class, () -> sch.addExam(e), "one exam per course");
            sch.removeExam(c);
            assertEquals(0, sch.examsOf(a, day(4)).size(), "examsOf after remove");
            assertEquals(0, sch.examCount(day(4)), "examCount after remove");
            sch.removeExam(c); // no-op
        });

        test("copy is independent of the original", () -> {
            Student a = s("A");
            Course c1 = course("C1", a);
            Course c2 = course("C2", s("B"));
            Schedule original = new Schedule();
            original.addExam(new Exam(c1, day(4), slot(1), List.of(new RoomAssignment(room("R1", 10), List.of(a)))));
            Schedule copy = original.copy();
            copy.removeExam(c1);
            copy.addExam(new Exam(c2, day(5), slot(1), List.of(new RoomAssignment(room("R1", 10), c2.getStudents()))));
            assertEquals(1, original.size(), "original size");
            assertTrue(original.examOf(c1).isPresent(), "original keeps C1");
            assertEquals(0, original.examCount(day(5)), "original day 5");
        });
    }
}
