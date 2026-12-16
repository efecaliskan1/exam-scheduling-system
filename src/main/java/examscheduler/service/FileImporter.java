package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Student;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads and validates the two input files (FR1-FR3, FR13-FR16). Parsing never touches the
 * ExamSession: the caller stores the data only when the whole file is accepted.
 *
 * <p>Course file: a course-code line followed by a bracketed, comma-separated student list line,
 * e.g. {@code CE101} then {@code ['S001', 'S002']}. Blank lines are ignored.
 *
 * <p>Classroom file: an optional title line, then {@code name;capacity} lines.
 */
public final class FileImporter {

    public ImportResult<List<Course>> importCourses(Path file) {
        try {
            return parseCourses(readLines(file));
        } catch (IOException e) {
            return ImportResult.failure(fileError(file, e, "course"));
        }
    }

    public ImportResult<List<Classroom>> importClassrooms(Path file) {
        try {
            return parseClassrooms(readLines(file));
        } catch (IOException e) {
            return ImportResult.failure(fileError(file, e, "classroom"));
        }
    }

    private static String fileError(Path file, IOException e, String expectedType) {
        String fileName = file != null && file.getFileName() != null ? file.getFileName().toString() : "selected file";
        boolean missingFile = (file != null && Files.notExists(file)) || e instanceof NoSuchFileException;
        if (missingFile) {
            return "The file " + fileName + " was not found. Please check the file path and select a valid "
                    + expectedType + " file.";
        }
        return "The file " + fileName + " could not be read as UTF-8 text.";
    }

    /** Reads UTF-8 lines, keeping physical line positions; an initial byte-order mark is removed. */
    static List<String> readLines(Path file) throws IOException {
        List<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
        if (!lines.isEmpty() && lines.get(0).startsWith("\uFEFF")) {
            lines.set(0, lines.get(0).substring(1));
        }
        return lines;
    }

    // ------------------------------------------------------------------ courses

    /** Parses course-file lines; element 0 is physical line 1. */
    public ImportResult<List<Course>> parseCourses(List<String> lines) {
        List<String> errors = new ArrayList<>();
        List<Course> courses = new ArrayList<>();
        Map<String, Integer> codeLines = new HashMap<>();
        Map<String, Student> canonical = new HashMap<>();

        String pendingCode = null;
        int pendingLine = 0;
        boolean pendingDuplicate = false;

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String text = lines.get(i).strip();
            if (text.isEmpty()) {
                continue;
            }
            boolean isList = text.startsWith("[");

            if (pendingCode == null) {
                if (isList) {
                    errors.add("Line " + lineNo + ": Enrollment list has no course code before it.");
                    continue;
                }
                if (text.contains(";")) {
                    errors.add("Line " + lineNo + ": Expected a course code (e.g. CE101), not a semicolon-separated "
                            + "classroom line. Did you select the classroom file by mistake?");
                    continue;
                }
                pendingCode = text;
                pendingLine = lineNo;
                pendingDuplicate = registerCode(text, lineNo, codeLines, errors);
                continue;
            }

            if (!isList) {
                String hint = text.contains(";")
                        ? " Hint: Classroom lines use 'name;capacity'; course files expect a bracketed list like ['S001', 'S002']."
                        : " Hint: Expected a student list like ['S001', 'S002'] after course code " + pendingCode + ".";
                errors.add("Line " + pendingLine + ": Missing enrollment list for course " + pendingCode + "." + hint);
                pendingCode = text;
                pendingLine = lineNo;
                pendingDuplicate = registerCode(text, lineNo, codeLines, errors);
                continue;
            }

            List<String> ids = parseStudentList(text, lineNo, errors);
            if (ids != null) {
                if (ids.isEmpty()) {
                    errors.add("Line " + lineNo + ": Course " + pendingCode + " has no registered students.");
                } else {
                    Set<String> seen = new LinkedHashSet<>();
                    boolean ok = true;
                    for (String id : ids) {
                        if (!seen.add(id)) {
                            errors.add("Line " + lineNo + ": Duplicate student " + id + " in " + pendingCode + ".");
                            ok = false;
                        }
                    }
                    if (ok && !pendingDuplicate) {
                        List<Student> students = new ArrayList<>(seen.size());
                        for (String id : seen) {
                            students.add(canonical.computeIfAbsent(id, Student::new));
                        }
                        courses.add(new Course(pendingCode, students));
                    }
                }
            }
            pendingCode = null;
        }
        if (pendingCode != null) {
            errors.add("Line " + pendingLine + ": Missing enrollment list for course " + pendingCode
                    + ". Hint: Expected a line like ['S001', 'S002'].");
        }
        if (errors.isEmpty() && courses.isEmpty()) {
            errors.add("The course file contains no courses. Hint: Expected course codes and student lists like ['S001', 'S002'].");
        }
        return errors.isEmpty() ? ImportResult.success(List.copyOf(courses)) : ImportResult.failure(errors);
    }

    private static boolean registerCode(String code, int lineNo, Map<String, Integer> codeLines, List<String> errors) {
        Integer first = codeLines.putIfAbsent(code, lineNo);
        if (first != null) {
            errors.add("Line " + lineNo + ": Duplicate course code " + code + " (first defined on line " + first + ").");
            return true;
        }
        return false;
    }

    /**
     * Parses "[a, 'b', "c"]". Quotes are optional, paired and removed. Returns null after adding an
     * error. The text is never evaluated as code.
     */
    static List<String> parseStudentList(String text, int lineNo, List<String> errors) {
        if (!text.endsWith("]")) {
            errors.add("Line " + lineNo + ": Enrollment list must start with '[' and end with ']'.");
            return null;
        }
        String inner = text.substring(1, text.length() - 1).strip();
        List<String> tokens = new ArrayList<>();
        if (inner.isEmpty()) {
            return tokens;
        }
        int i = 0;
        int n = inner.length();
        while (true) {
            while (i < n && Character.isWhitespace(inner.charAt(i))) {
                i++;
            }
            if (i >= n) {
                errors.add("Line " + lineNo + ": Empty student ID in enrollment list.");
                return null;
            }
            char c = inner.charAt(i);
            String token;
            if (c == '\'' || c == '"') {
                int close = inner.indexOf(c, i + 1);
                if (close < 0) {
                    errors.add("Line " + lineNo + ": Unmatched quote in enrollment list.");
                    return null;
                }
                token = inner.substring(i + 1, close).strip();
                i = close + 1;
            } else {
                int comma = inner.indexOf(',', i);
                int end = comma < 0 ? n : comma;
                token = inner.substring(i, end).strip();
                if (token.indexOf('\'') >= 0 || token.indexOf('"') >= 0) {
                    errors.add("Line " + lineNo + ": Unmatched quote in enrollment list.");
                    return null;
                }
                i = end;
            }
            if (token.isEmpty()) {
                errors.add("Line " + lineNo + ": Empty student ID in enrollment list.");
                return null;
            }
            if (token.indexOf('[') >= 0 || token.indexOf(']') >= 0) {
                errors.add("Line " + lineNo + ": Nested or misplaced brackets in enrollment list.");
                return null;
            }
            tokens.add(token);
            while (i < n && Character.isWhitespace(inner.charAt(i))) {
                i++;
            }
            if (i >= n) {
                return tokens;
            }
            if (inner.charAt(i) != ',') {
                errors.add("Line " + lineNo + ": Expected ',' between student IDs.");
                return null;
            }
            i++;
        }
    }

    // ------------------------------------------------------------------ classrooms

    /** Parses classroom-file lines; element 0 is physical line 1. */
    public ImportResult<List<Classroom>> parseClassrooms(List<String> lines) {
        List<String> errors = new ArrayList<>();
        List<Classroom> rooms = new ArrayList<>();
        Map<String, Integer> nameLines = new HashMap<>();
        boolean firstSeen = false;

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String text = lines.get(i).strip();
            if (text.isEmpty()) {
                continue;
            }
            if (!firstSeen) {
                firstSeen = true;
                if (text.startsWith("[")) {
                    errors.add("Line " + lineNo + ": Expected classroom entries in 'name;capacity' format, "
                            + "not a course student list. Did you select the course file by mistake?");
                    continue;
                }
                if (!looksLikeRecord(text)) {
                    continue; // title / header line, e.g. "Classroom;Capacity"
                }
            }
            String[] fields = text.split(";", -1);
            if (fields.length != 2) {
                String hint = text.startsWith("[")
                        ? " Hint: Did you select the course file instead of the classroom file?"
                        : " Hint: Use 'name;capacity' (e.g. D101;45).";
                errors.add("Line " + lineNo + ": Expected exactly two fields: name;capacity." + hint);
                continue;
            }
            String name = fields[0].strip();
            String capText = fields[1].strip();
            boolean ok = true;
            if (name.isEmpty()) {
                errors.add("Line " + lineNo + ": Classroom name is empty.");
                ok = false;
            } else {
                Integer first = nameLines.putIfAbsent(name, lineNo);
                if (first != null) {
                    errors.add("Line " + lineNo + ": Duplicate classroom name " + name
                            + " (first defined on line " + first + ").");
                    ok = false;
                }
            }
            int capacity = parsePositiveInt(capText);
            if (capacity <= 0) {
                errors.add("Line " + lineNo + ": Capacity must be a positive integer.");
                ok = false;
            }
            if (ok) {
                rooms.add(new Classroom(name, capacity));
            }
        }
        if (errors.isEmpty() && rooms.isEmpty()) {
            errors.add("The classroom file contains no classrooms. Hint: Expected lines like 'name;capacity'.");
        }
        return errors.isEmpty() ? ImportResult.success(List.copyOf(rooms)) : ImportResult.failure(errors);
    }

    /**
     * The first line is a classroom record (not a title) when its second field is a whole number,
     * even an invalid one such as 0 or -5: then it is validated like every other line and never
     * skipped silently. A title such as "Classroom;Capacity" has a non-numeric second field.
     */
    private static boolean looksLikeRecord(String text) {
        String[] fields = text.split(";", -1);
        return fields.length == 2 && fields[1].strip().matches("[+-]?\\d+");
    }

    /** Returns the value, or -1 when the text is not a positive base-10 int. */
    private static int parsePositiveInt(String s) {
        if (s.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
        }
        try {
            int v = Integer.parseInt(s);
            return v > 0 ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}