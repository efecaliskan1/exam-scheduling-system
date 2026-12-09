package examscheduler.service;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.domain.ExamDay;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.domain.TimeSlot;

import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/**
 * In-memory state of one program run: accepted courses, classrooms, the exam period and at most
 * one current validated schedule. Nothing is saved to disk. Every accepted input or period change
 * clears the current schedule (FR19); a rejected change leaves everything as it was (FR16, FR17).
 */
public final class ExamSession {

    private volatile List<Course> courses = List.of();
    private volatile List<Classroom> classrooms = List.of();
    private final ExamPeriod period = new ExamPeriod();
    private volatile Schedule schedule;

    public List<Course> getCourses() {
        return courses;
    }

    public List<Classroom> getClassrooms() {
        return classrooms;
    }

    /** The accepted period. Edit it only through the add/remove methods of this class. */
    public ExamPeriod getPeriod() {
        return period;
    }

    public Optional<Schedule> getSchedule() {
        return Optional.ofNullable(schedule);
    }

    /** Replaces the accepted course data  and clears the old schedule. */
    public void setCourses(List<Course> newCourses) {
        courses = List.copyOf(newCourses);
        clearSchedule();
    }

    /** Replaces the accepted classroom data and clears the old schedule. */
    public void setClassrooms(List<Classroom> newClassrooms) {
        classrooms = List.copyOf(newClassrooms);
        clearSchedule();
    }

    /** Adds a day; throws IllegalArgumentException (and changes nothing) for a duplicate date. */
    public void addDay(ExamDay day) {
        period.addDay(day);
        clearSchedule();
    }

    public void removeDay(ExamDay day) {
        if (period.removeDay(day)) {
            clearSchedule();
        }
    }

    /** Adds a slot; throws IllegalArgumentException (and changes nothing) for an overlapping slot. */
    public void addSlot(TimeSlot slot) {
        period.addSlot(slot);
        clearSchedule();
    }

    public void removeSlot(TimeSlot slot) {
        if (period.removeSlot(slot)) {
            clearSchedule();
        }
    }

    /** Called by Scheduler only, after full validation. */
    public void setSchedule(Schedule validated) {
        schedule = validated;
    }

    public void clearSchedule() {
        schedule = null;
    }

    public boolean hasCourses() {
        return !courses.isEmpty();
    }

    public boolean hasClassrooms() {
        return !classrooms.isEmpty();
    }

    /** UI readiness hint for FR18. Scheduler still performs the authoritative check. */
    public boolean isReadyToGenerate() {
        return hasCourses() && hasClassrooms() && !period.isEmpty();
    }

    /** All registered students across courses, sorted by ID. */
    public List<Student> getStudents() {
        TreeSet<Student> all = new TreeSet<>();
        for (Course c : courses) {
            all.addAll(c.getStudents());
        }
        return List.copyOf(all);
    }
}
