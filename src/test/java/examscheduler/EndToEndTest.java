package examscheduler;

import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamDay;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.service.ClassroomAssigner;
import examscheduler.service.ConstraintChecker;
import examscheduler.service.ExamSession;
import examscheduler.service.FileImporter;
import examscheduler.service.ScheduleExporter;
import examscheduler.service.ScheduleResult;
import examscheduler.service.ScheduleViewService;
import examscheduler.service.Scheduler;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static examscheduler.TestSupport.assertEquals;
import static examscheduler.TestSupport.assertTrue;
import static examscheduler.TestSupport.test;

/**
 * Whole workflow without the UI: import the original sample files, set a period, generate,
 * check the result through the views, export, and check the rejected-import rule (NFR8, FR16).
 */
public final class EndToEndTest {

    private EndToEndTest() {
    }

    public static void run() {
        test("import -> period -> generate -> views -> export", () -> {
            FileImporter importer = new FileImporter();
            ExamSession session = new ExamSession();
            session.setCourses(importer.importCourses(Path.of("sample-data/sampleData_AllAttendanceLists.csv"))
                    .getData().orElseThrow());
            session.setClassrooms(importer.importClassrooms(
                    Path.of("sample-data/sampleData_AllClassroomsAndTheirCapacities.csv")).getData().orElseThrow());
            // Two working weeks (weekends skipped) and four slots, like the NFR7 case
            LocalDate d = LocalDate.of(2027, 1, 4);
            while (session.getPeriod().getDays().size() < 10) {
                if (d.getDayOfWeek().getValue() <= 5) {
                    session.addDay(new ExamDay(d));
                }
                d = d.plusDays(1);
            }
            for (int h : new int[] {9, 11, 13, 15}) {
                session.addSlot(new examscheduler.domain.TimeSlot(LocalTime.of(h, 0), LocalTime.of(h + 1, 30)));
            }

            ScheduleResult result = new Scheduler(new ConstraintChecker(), new ClassroomAssigner()).generate(session);
            assertTrue(result.isSuccess(), result.getErrorMessage());
            Schedule schedule = session.getSchedule().orElseThrow();
            assertTrue(new ConstraintChecker().validate(schedule, session.getCourses(), session.getClassrooms(),
                    session.getPeriod()), "published schedule is valid");

            ScheduleViewService views = new ScheduleViewService();
            for (Course c : session.getCourses()) {
                int seated = views.getCourseExam(schedule, c).orElseThrow().rooms().stream()
                        .mapToInt(ScheduleViewService.RoomCount::studentCount).sum();
                assertEquals(c.getStudentCount(), seated, "course view count for " + c);
            }
            for (Student s : session.getStudents()) {
                int expected = (int) session.getCourses().stream().filter(c -> c.getStudents().contains(s)).count();
                assertEquals(expected, views.getStudentSchedule(schedule, s).size(), "student view for " + s);
            }

            Path out = Files.createTempFile("schedule", ".csv");
            new ScheduleExporter().exportToFile(schedule, out);
            List<String> lines = Files.readAllLines(out);
            assertEquals(21, lines.size(), "header + 20 exams");
            Files.deleteIfExists(out);

            int rooms = 0;
            for (Exam e : schedule.getExams()) {
                for (RoomAssignment ra : e.getRoomAssignments()) {
                    rooms++;
                    assertTrue(ra.getStudents().size() <= ra.getClassroom().getCapacity(), "capacity");
                }
            }
            assertEquals(20, rooms, "each 40-student course fits one 40-seat room");
        });

        test("rejected import keeps accepted data and schedule (FR16, NFR8)", () -> {
            FileImporter importer = new FileImporter();
            ExamSession session = new ExamSession();
            session.setCourses(importer.parseCourses(List.of("A", "['s1']")).getData().orElseThrow());
            session.setClassrooms(importer.parseClassrooms(List.of("R1;5")).getData().orElseThrow());
            session.addDay(new ExamDay(LocalDate.of(2027, 1, 4)));
            session.addSlot(new examscheduler.domain.TimeSlot(LocalTime.of(9, 0), LocalTime.of(10, 0)));
            assertTrue(new Scheduler(new ConstraintChecker(), new ClassroomAssigner()).generate(session).isSuccess(), "ok");

            var bad = importer.parseClassrooms(List.of("R1;0"));
            assertTrue(!bad.isSuccess(), "bad file rejected");
            // the UI only calls setClassrooms on success, so nothing changes:
            assertEquals(1, session.getClassrooms().size(), "rooms kept");
            assertTrue(session.getSchedule().isPresent(), "schedule kept");
        });

        test("period change clears the schedule; invalid change does not (FR17, FR19)", () -> {
            ExamSession session = new ExamSession();
            session.setCourses(List.of(new Course("A", List.of(new Student("s1")))));
            session.setClassrooms(List.of(new examscheduler.domain.Classroom("R1", 5)));
            ExamDay day = new ExamDay(LocalDate.of(2027, 1, 4));
            session.addDay(day);
            session.addSlot(new examscheduler.domain.TimeSlot(LocalTime.of(9, 0), LocalTime.of(10, 0)));
            new Scheduler(new ConstraintChecker(), new ClassroomAssigner()).generate(session);
            assertTrue(session.getSchedule().isPresent(), "generated");
            try {
                session.addDay(day);
            } catch (IllegalArgumentException expected) {
                // rejected
            }
            assertTrue(session.getSchedule().isPresent(), "rejected edit keeps schedule");
            session.addDay(new ExamDay(LocalDate.of(2027, 1, 5)));
            assertTrue(session.getSchedule().isEmpty(), "accepted edit clears schedule");
        });
    }
}
