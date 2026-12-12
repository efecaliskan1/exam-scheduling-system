package examscheduler.service;

import examscheduler.domain.Schedule;

import java.util.Objects;
import java.util.Optional;

/**
 * Outcome of Scheduler.generate() (design P7). A success always carries a complete, validated
 * Schedule; a failure carries only an English message and never a partial schedule (FR28, FR29).
 */
public final class ScheduleResult {

    // Exact user messages from the Design Document (P5 6.6 / P7 7.4 / P8 8.5).
    public static final String MISSING_INPUT =
            "Import both files and add at least one day and one slot.";
    public static final String CAPACITY_SHORTAGE =
            "A course exceeds total seating capacity.";
    public static final String DEAD_END =
            "No valid schedule could be found. Try adding exam days or time slots.";
    public static final String TIMEOUT =
            "No schedule found within the time limit. Try adding exam days or time slots.";
    public static final String VALIDATION_FAILED =
            "A valid schedule could not be created.";

    private final Schedule schedule;
    private final String errorMessage;

    private ScheduleResult(Schedule schedule, String errorMessage) {
        this.schedule = schedule;
        this.errorMessage = errorMessage;
    }

    public static ScheduleResult success(Schedule schedule) {
        return new ScheduleResult(Objects.requireNonNull(schedule, "schedule"), "");
    }

    public static ScheduleResult failure(String errorMessage) {
        return new ScheduleResult(null, Objects.requireNonNull(errorMessage, "errorMessage"));
    }

    public boolean isSuccess() {
        return schedule != null;
    }

    public Optional<Schedule> getSchedule() {
        return Optional.ofNullable(schedule);
    }

    /** English failure text; empty on success. */
    public String getErrorMessage() {
        return errorMessage;
    }

    /** True when adding days or slots may help (FR30); false for a pure seat shortage. */
    public boolean suggestsPeriodExtension() {
        return DEAD_END.equals(errorMessage) || TIMEOUT.equals(errorMessage);
    }
}
