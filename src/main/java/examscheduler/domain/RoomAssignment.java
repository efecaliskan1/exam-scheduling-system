package examscheduler.domain;

import java.util.List;
import java.util.Objects;

/** The students of one exam who sit in one classroom. */
public final class RoomAssignment {

    private final Classroom classroom;
    private final List<Student> students;

    public RoomAssignment(Classroom classroom, List<Student> students) {
        this.classroom = Objects.requireNonNull(classroom, "classroom");
        this.students = List.copyOf(students);
    }

    public Classroom getClassroom() {
        return classroom;
    }

    public List<Student> getStudents() {
        return students;
    }

    @Override
    public String toString() {
        return classroom.getName() + "(" + students.size() + ")";
    }
}
