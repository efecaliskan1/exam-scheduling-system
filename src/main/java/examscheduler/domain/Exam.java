package examscheduler.domain;

import java.util.List;
import java.util.Objects;

/** The exam of one course: its day, time slot and classrooms. */
public final class Exam {

    private final Course course;
    private final ExamDay day;
    private final TimeSlot slot;
    private final List<RoomAssignment> roomAssignments;

    public Exam(Course course, ExamDay day, TimeSlot slot, List<RoomAssignment> roomAssignments) {
        this.course = Objects.requireNonNull(course, "course");
        this.day = Objects.requireNonNull(day, "day");
        this.slot = Objects.requireNonNull(slot, "slot");
        this.roomAssignments = List.copyOf(roomAssignments);
    }

    public Course getCourse() {
        return course;
    }

    public ExamDay getDay() {
        return day;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public List<RoomAssignment> getRoomAssignments() {
        return roomAssignments;
    }

    @Override
    public String toString() {
        return course + " @ " + day + " " + slot + " " + roomAssignments;
    }
}
