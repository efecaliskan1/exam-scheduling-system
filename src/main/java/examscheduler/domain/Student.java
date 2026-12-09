package examscheduler.domain;

import java.util.Objects;

/** A registered student, identified by a unique ID (kept as a string, leading zeros included). */
public final class Student implements Comparable<Student> {

    private final String id;

    public Student(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Student ID must not be empty.");
        }
        this.id = id;
    }

    public String getId() {
        return id;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Student s && id.equals(s.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public int compareTo(Student other) {
        return id.compareTo(Objects.requireNonNull(other).id);
    }

    @Override
    public String toString() {
        return id;
    }
}
