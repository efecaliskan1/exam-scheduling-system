package examscheduler.service;

import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.course;
import static examscheduler.TestSupport.day;
import static examscheduler.TestSupport.room;
import static examscheduler.TestSupport.slot;
import static examscheduler.TestSupport.test;

/** CSV export (Design 4.5; FR11). */
public final class ScheduleExporterTest {

    private ScheduleExporterTest() {
    }

    public static void run() {
        ScheduleExporter exporter = new ScheduleExporter();
        Course late = course("MATH102", "M", 3);
        Course early = course("CE101", "C", 3);
        Course odd = course("X,\"Y\"", "X", 1);
        Schedule s = new Schedule();
        s.addExam(new Exam(late, day(5), slot(2), List.of(new RoomAssignment(room("R2", 40), late.getStudents()))));
        s.addExam(new Exam(early, day(4), slot(1), List.of(
                new RoomAssignment(room("R1", 2), early.getStudents().subList(0, 2)),
                new RoomAssignment(room("R3", 2), early.getStudents().subList(2, 3)))));
        s.addExam(new Exam(odd, day(6), slot(1), List.of(new RoomAssignment(room("R1", 2), odd.getStudents()))));

        test("header, order, times and room list", () -> {
            String[] lines = exporter.toCsv(s).split("\r\n");
            assertEquals(ScheduleExporter.HEADER, lines[0], "header");
            assertEquals("CE101,2027-01-04,09:00,10:00,R1;R3", lines[1], "first row sorted by date");
            assertEquals("MATH102,2027-01-05,11:00,12:00,R2", lines[2], "second row");
        });

        test("fields with commas or quotes are quoted", () -> {
            String[] lines = exporter.toCsv(s).split("\r\n");
            assertEquals("\"X,\"\"Y\"\"\",2027-01-06,09:00,10:00,R1", lines[3], "escaped");
        });

        test("writes the file and replaces an existing one", () -> {
            Path dir = Files.createTempDirectory("export");
            Path target = dir.resolve("schedule.csv");
            Files.writeString(target, "old");
            exporter.exportToFile(s, target);
            String content = Files.readString(target, StandardCharsets.UTF_8);
            assertTrue(content.startsWith(ScheduleExporter.HEADER), "new content");
            try (var files = Files.list(dir)) {
                assertEquals(1L, files.count(), "no temp file left");
            }
        });
    }
}
