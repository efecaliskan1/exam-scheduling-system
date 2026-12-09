package examscheduler.domain;

import java.util.List;

/** A course with its code and registered students. Immutable; equality uses the course code. */
public final class Course implements Comparable<Course> {

    private final String code;
    private final List<Student> students;

    public Course(String code, List<Student> students) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Course code must not be empty.");
        }
        this.code = code;
        this.students = List.copyOf(students);
    }

    public String getCode() {
        return code;
    }

    /** Registered students in course-file order (read-only). */
    public List<Student> getStudents() {
        return students;
    }

    public int getStudentCount() {
        return students.size();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Course c && code.equals(c.code));
    }

    @Override
    public int hashCode() {
        return code.hashCode();
    }

    @Override
    public int compareTo(Course other) {
        return code.compareTo(other.code);
    }

    @Override
    public String toString() {
        return code;
    }
}
