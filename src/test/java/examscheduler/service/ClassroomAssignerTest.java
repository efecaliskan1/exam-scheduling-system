package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** Room allocation and splitting (Design 5.2-5.4; FR21-FR24). */
public final class ClassroomAssignerTest {

    private ClassroomAssignerTest() {
    }

    public static void run() {
        Classroom r1 = room("R1", 40);
        Classroom r2 = room("R2", 40);
        Classroom r3 = room("R3", 30);
        Classroom r4 = room("R4", 60);
        List<Classroom> rooms = List.of(r1, r2, r3, r4);

        test("85 students -> R4 (60) + R3 (25), Design 5.3 example", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(rooms);
            Course ce201 = course("CE201", "S", 85);
            List<RoomAssignment> ras = a.tryAssign(ce201, day(4), slot(1), new Schedule()).orElseThrow();
            assertEquals(2, ras.size(), "two rooms");
            assertEquals(r4, ras.get(0).getClassroom(), "largest first");
            assertEquals(60, ras.get(0).getStudents().size(), "R4 full");
            assertEquals(r3, ras.get(1).getClassroom(), "smallest adequate last room");
            assertEquals(25, ras.get(1).getStudents().size(), "remainder");
            assertEquals("S001", ras.get(0).getStudents().get(0).getId(), "input order kept");
            assertEquals("S061", ras.get(1).getStudents().get(0).getId(), "continues in order");
        });

        test("every student seated exactly once", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(rooms);
            Course big = course("BIG", "B", 150);
            List<RoomAssignment> ras = a.tryAssign(big, day(4), slot(1), new Schedule()).orElseThrow();
            HashSet<Object> seen = new HashSet<>();
            int total = 0;
            for (RoomAssignment ra : ras) {
                assertTrue(ra.getStudents().size() <= ra.getClassroom().getCapacity(), "capacity");
                seen.addAll(ra.getStudents());
                total += ra.getStudents().size();
            }
            assertEquals(150, total, "total seated");
            assertEquals(150, seen.size(), "no duplicates");
        });

        test("counterexample: busy rooms make the slot fail (FR24)", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(rooms);
            Schedule sch = new Schedule();
            Course other1 = course("X1", "X", 60);
            Course other2 = course("X2", "Y", 40);
            sch.addExam(new Exam(other1, day(4), slot(1), List.of(new RoomAssignment(r4, other1.getStudents()))));
            sch.addExam(new Exam(other2, day(4), slot(1), List.of(new RoomAssignment(r1, other2.getStudents()))));
            Optional<List<RoomAssignment>> res = a.tryAssign(course("CE201", "S", 85), day(4), slot(1), sch);
            assertTrue(res.isEmpty(), "only 70 free seats");
            assertTrue(a.tryAssign(course("CE201", "S", 85), day(4), slot(2), sch).isPresent(), "other slot ok");
        });

        test("82 students in three 40-seat rooms -> 40, 40, 2", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(List.of(room("A", 40), room("B", 40), room("C", 40)));
            List<RoomAssignment> ras = a.tryAssign(course("C", "S", 82), day(4), slot(1), new Schedule()).orElseThrow();
            assertEquals(3, ras.size(), "three rooms");
            assertEquals(2, ras.get(2).getStudents().size(), "small remainder allowed");
        });

        test("very large capacities do not overflow", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(List.of(room("Huge", Integer.MAX_VALUE), room("Small", 10)));
            assertEquals((long) Integer.MAX_VALUE + 10, a.getTotalCapacity(), "sum as long");
            assertTrue(a.tryAssign(course("C", "S", 50), day(4), slot(1), new Schedule()).isPresent(), "still assigns");
        });

        test("total capacity is cached by prepare()", () -> {
            ClassroomAssigner a = new ClassroomAssigner();
            a.prepare(rooms);
            assertEquals(170L, a.getTotalCapacity(), "40+40+30+60");
        });
    }
}
