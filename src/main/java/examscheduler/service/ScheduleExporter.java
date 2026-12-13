package examscheduler.service;

import examscheduler.domain.Exam;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;
import examscheduler.domain.TimeSlot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

/**
 * Writes a validated schedule to a spreadsheet-compatible CSV file (FR11):
 * CourseCode,ExamDate,StartTime,EndTime,Classrooms - one row per exam, sorted by date, time, code.
 * A temporary file is written first and moved over the target only after a complete write.
 */
public final class ScheduleExporter {

    public static final String HEADER = "CourseCode,ExamDate,StartTime,EndTime,Classrooms";

    public void exportToFile(Schedule schedule, Path target) throws IOException {
        String content = toCsv(schedule);
        Path dir = target.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(dir, "export-", ".tmp");
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** CSV text with CRLF line endings, which Excel on Windows opens directly. */
    public String toCsv(Schedule schedule) {
        List<Exam> exams = new ArrayList<>(schedule.getExams());
        exams.sort(Comparator
                .comparing((Exam e) -> e.getDay().getDate())
                .thenComparing(e -> e.getSlot().getStart())
                .thenComparing(e -> e.getCourse().getCode()));
        StringBuilder sb = new StringBuilder(HEADER).append("\r\n");
        for (Exam e : exams) {
            StringJoiner rooms = new StringJoiner(";");
            for (RoomAssignment ra : e.getRoomAssignments()) {
                rooms.add(ra.getClassroom().getName());
            }
            sb.append(field(e.getCourse().getCode())).append(',')
                    .append(e.getDay().getDate()).append(',')
                    .append(e.getSlot().getStart().format(TimeSlot.FORMAT)).append(',')
                    .append(e.getSlot().getEnd().format(TimeSlot.FORMAT)).append(',')
                    .append(field(rooms.toString())).append("\r\n");
        }
        return sb.toString();
    }

    /** Quotes a field containing a comma, quote or line break; embedded quotes are doubled. */
    static String field(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
