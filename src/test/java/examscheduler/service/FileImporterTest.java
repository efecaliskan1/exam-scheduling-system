package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertFalse;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.test;

public final class FileImporterTest {

    private FileImporterTest() {
    }

    public static void run() {
        FileImporter importer = new FileImporter();

        test("valid course file with shared student identity", () -> {
            ImportResult<List<Course>> r = importer.parseCourses(List.of(
                    "CE101", "['S001', 'S002', 'S003']", "", "MATH102", "[\"S002\", S004]"));
            assertTrue(r.isSuccess(), "accepted: " + r.getErrors());
            List<Course> courses = r.getData().orElseThrow();
            assertEquals(2, courses.size(), "course count");
            assertEquals("S002", courses.get(1).getStudents().get(0).getId(), "unquoted/double quotes");
            assertTrue(courses.get(0).getStudents().get(1) == courses.get(1).getStudents().get(0),
                    "same canonical Student object");
        });

        test("course file errors match Design 4.3 example", () -> {
            ImportResult<List<Course>> r = importer.parseCourses(List.of(
                    "CE101", "['S001', 'S001']", "CE101", "[]", "CE103"));
            assertFalse(r.isSuccess(), "rejected");
            List<String> e = r.getErrors();
            assertEquals(4, e.size(), "error count " + e);
            assertTrue(e.get(0).startsWith("Line 2: Duplicate student S001"), e.get(0));
            assertTrue(e.get(1).startsWith("Line 3: Duplicate course code CE101"), e.get(1));
            assertTrue(e.get(2).startsWith("Line 4: Course CE101 has no registered students"), e.get(2));
            assertTrue(e.get(3).startsWith("Line 5: Missing enrollment list"), e.get(3));
        });

        test("malformed lists are reported", () -> {
            assertFalse(importer.parseCourses(List.of("A", "['S1', 'S2'")).isSuccess(), "missing ]");
            assertFalse(importer.parseCourses(List.of("A", "['S1, 'S2']")).isSuccess(), "unmatched quote");
            assertFalse(importer.parseCourses(List.of("A", "['S1',, 'S2']")).isSuccess(), "empty token");
            assertFalse(importer.parseCourses(List.of("['S1']")).isSuccess(), "list without code");
            assertFalse(importer.parseCourses(List.of("", "  ")).isSuccess(), "empty file");
        });

        test("classroom file errors match Design 4.2 example", () -> {
            ImportResult<List<Classroom>> r = importer.parseClassrooms(List.of(
                    "Classroom;Capacity", "R1;40", "R2;0", "R1;30", "R3;abc"));
            assertFalse(r.isSuccess(), "rejected");
            List<String> e = r.getErrors();
            assertEquals(3, e.size(), "error count " + e);
            assertTrue(e.get(0).startsWith("Line 3: Capacity must be a positive integer"), e.get(0));
            assertTrue(e.get(1).startsWith("Line 4: Duplicate classroom name R1"), e.get(1));
            assertTrue(e.get(2).startsWith("Line 5: Capacity must be a positive integer"), e.get(2));
        });

        test("classroom file: header optional, extra fields and overflow rejected", () -> {
            assertEquals(2, importer.parseClassrooms(List.of("R1;40", "R2; 30 ")).getData().orElseThrow().size(),
                    "no header");
            assertFalse(importer.parseClassrooms(List.of("T", "R1;40;x")).isSuccess(), "three fields");
            assertFalse(importer.parseClassrooms(List.of("T", "R1;99999999999")).isSuccess(), "int overflow");
            assertFalse(importer.parseClassrooms(List.of("T", "R1;-5")).isSuccess(), "negative");
        });

        test("invalid first classroom line is reported, not skipped as a title", () -> {
            ImportResult<List<Classroom>> r = importer.parseClassrooms(List.of("R1;0", "R2;40"));
            assertFalse(r.isSuccess(), "R1;0 must be rejected");
            assertTrue(r.getErrors().get(0).startsWith("Line 1: Capacity must be a positive integer"),
                    r.getErrors().toString());
            assertFalse(importer.parseClassrooms(List.of("R1;-5", "R2;40")).isSuccess(), "negative first line");
            assertTrue(importer.parseClassrooms(List.of("Classroom;Capacity", "R2;40")).isSuccess(), "real title");
        });

        test("nested or misplaced brackets are rejected", () -> {
            assertFalse(importer.parseCourses(List.of("A", "[[s1]]")).isSuccess(), "[[s1]]");
            assertFalse(importer.parseCourses(List.of("A", "['s1', [s2]]")).isSuccess(), "inner list");
            assertFalse(importer.parseCourses(List.of("A", "['s]1']")).isSuccess(), "bracket in quoted id");
        });

        test("sample data files import (20 courses, 10 rooms)", () -> {
            ImportResult<List<Course>> c = importer.importCourses(Path.of("sample-data/sampleData_AllAttendanceLists.csv"));
            ImportResult<List<Classroom>> r = importer.importClassrooms(
                    Path.of("sample-data/sampleData_AllClassroomsAndTheirCapacities.csv"));
            assertTrue(c.isSuccess(), "courses " + c.getErrors());
            assertTrue(r.isSuccess(), "rooms " + r.getErrors());
            assertEquals(20, c.getData().orElseThrow().size(), "courses");
            assertEquals(10, r.getData().orElseThrow().size(), "rooms");
        });

        test("byte-order mark and unreadable file", () -> {
            Path tmp = Files.createTempFile("rooms", ".csv");
            Files.writeString(tmp, "﻿R1;40\r\nR2;30\r\n", StandardCharsets.UTF_8);
            assertEquals(2, importer.importClassrooms(tmp).getData().orElseThrow().size(), "BOM stripped");
            Files.write(tmp, new byte[] {(byte) 0xC3, (byte) 0x28});
            ImportResult<List<Classroom>> bad = importer.importClassrooms(tmp);
            assertFalse(bad.isSuccess(), "invalid UTF-8 rejected");
            assertTrue(importer.importCourses(tmp.resolveSibling("does-not-exist.csv")).getErrors().size() == 1,
                    "missing file gives one file-level error");
            Files.deleteIfExists(tmp);
        });
    }
}
