package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.Exam;
import examscheduler.domain.ExamDay;
import examscheduler.domain.RoomAssignment;
import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.domain.TimeSlot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class ClassroomAssigner {

    private static final Comparator<Classroom> ROOM_ORDER =
            Comparator.comparingInt(Classroom::getCapacity).reversed().thenComparing(Classroom::getName);

    private List<Classroom> roomOrder = List.of();
    private long totalCapacity;

    public void prepare(List<Classroom> classrooms) {
        List<Classroom> sorted = new ArrayList<>(classrooms);
        sorted.sort(ROOM_ORDER);
        roomOrder = List.copyOf(sorted);
        totalCapacity = 0;
        for (Classroom r : roomOrder) {
            totalCapacity += r.getCapacity();
        }
    }

    public long getTotalCapacity() {
        return totalCapacity;
    }

    public Optional<List<RoomAssignment>> tryAssign(Course course, ExamDay day, TimeSlot slot, Schedule schedule) {
        List<Student> students = course.getStudents();
        int n = students.size();

        Set<Classroom> busy = new HashSet<>();
        for (Exam exam : schedule.examsAt(day, slot)) {
            for (RoomAssignment ra : exam.getRoomAssignments()) {
                busy.add(ra.getClassroom());
            }
        }
        List<Classroom> free = new ArrayList<>(roomOrder.size());
        long freeCapacity = 0;
        for (Classroom r : roomOrder) {
            if (!busy.contains(r)) {
                free.add(r);
                freeCapacity += r.getCapacity();
            }
        }
        if (freeCapacity < n) {
            return Optional.empty();
        }

        // Minimum number of rooms k: largest rooms first.
        long acc = 0;
        int k = 0;
        for (Classroom r : free) {
            acc += r.getCapacity();
            k++;
            if (acc >= n) {
                break;
            }
        }
        List<Classroom> chosen = new ArrayList<>(free.subList(0, k - 1));
        long prefixCapacity = 0;
        for (Classroom r : chosen) {
            prefixCapacity += r.getCapacity();
        }
        long remainder = n - prefixCapacity;

        Classroom last = null;
        for (int i = k - 1; i < free.size(); i++) {
            Classroom r = free.get(i);
            if (r.getCapacity() >= remainder
                    && (last == null
                    || r.getCapacity() < last.getCapacity()
                    || (r.getCapacity() == last.getCapacity() && r.getName().compareTo(last.getName()) < 0))) {
                last = r;
            }
        }
        chosen.add(last); // never null: free[k-1] itself is adequate

        List<RoomAssignment> result = new ArrayList<>(chosen.size());
        int pos = 0;
        for (Classroom room : chosen) {
            int take = Math.min(room.getCapacity(), n - pos);
            result.add(new RoomAssignment(room, students.subList(pos, pos + take)));
            pos += take;
        }
        return Optional.of(result);
    }
}
