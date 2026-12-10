package examscheduler;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.ExamDay;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.Student;
import examscheduler.domain.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TestSupport {

    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    private TestSupport() {
    }

    @FunctionalInterface
    public interface Body {
        void run() throws Exception;
    }

    public static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("  PASS  " + name);
        } catch (Throwable t) {
            failures.add(name + " -> " + t);
            System.out.println("  FAIL  " + name + " -> " + t);
        }
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " (expected <" + expected + "> but was <" + actual + ">)");
        }
    }

    public static void assertThrows(Class<? extends Throwable> type, Body body, String message) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError(message + " (threw " + t + ")");
        }
        throw new AssertionError(message + " (nothing was thrown)");
    }

    public static int passed() {
        return passed;
    }

    public static List<String> failures() {
        return failures;
    }


    public static Student s(String id) {
        return new Student(id);
    }

    public static Course course(String code, Student... students) {
        return new Course(code, List.of(students));
    }

    /** Course with students prefix001..prefixNNN. */
    public static Course course(String code, String prefix, int count) {
        List<Student> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            list.add(new Student(String.format("%s%03d", prefix, i)));
        }
        return new Course(code, list);
    }

    public static Classroom room(String name, int capacity) {
        return new Classroom(name, capacity);
    }

    public static ExamDay day(int dayOfMonth) {
        return new ExamDay(LocalDate.of(2027, 1, dayOfMonth));
    }

    /** Slot n (1-based) on a 2-hour grid: S1 09:00-10:00, S2 11:00-12:00, S3 13:00-14:00 ... */
    public static TimeSlot slot(int n) {
        LocalTime start = LocalTime.of(7 + 2 * n, 0);
        return new TimeSlot(start, start.plusHours(1));
    }

    /** Period with the given number of days (from 4 Jan 2027) and slots. */
    public static ExamPeriod period(int days, int slots) {
        ExamPeriod p = new ExamPeriod();
        for (int d = 0; d < days; d++) {
            p.addDay(day(4 + d));
        }
        for (int t = 1; t <= slots; t++) {
            p.addSlot(slot(t));
        }
        return p;
    }
}
