package examscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The accepted examination days and the daily time slots shared by every day (FR4, FR5, FR17).
 * Days are kept in date order and slots in time order. Invalid edits are rejected and leave the
 * period unchanged.
 */
public final class ExamPeriod {

    public static final String INVALID_PERIOD_MESSAGE =
            "The examination period contains duplicate dates or overlapping time slots. "
                    + "Correct the settings and try again.";

    private final List<ExamDay> days = new ArrayList<>();
    private final List<TimeSlot> slots = new ArrayList<>();

    public ExamPeriod() {
    }

    /** Creates a period from lists; throws IllegalArgumentException on duplicates or overlaps. */
    public ExamPeriod(List<ExamDay> days, List<TimeSlot> slots) {
        days.forEach(this::addDay);
        slots.forEach(this::addSlot);
    }

    /** Days in date order (read-only view). */
    public List<ExamDay> getDays() {
        return Collections.unmodifiableList(days);
    }

    /** Slots in time order, the same for every day (read-only view). */
    public List<TimeSlot> getSlots() {
        return Collections.unmodifiableList(slots);
    }

    public void addDay(ExamDay day) {
        if (days.contains(day)) {
            throw new IllegalArgumentException(INVALID_PERIOD_MESSAGE);
        }
        days.add(day);
        Collections.sort(days);
    }

    public boolean removeDay(ExamDay day) {
        return days.remove(day);
    }

    public void addSlot(TimeSlot slot) {
        for (TimeSlot existing : slots) {
            if (existing.overlaps(slot)) {
                throw new IllegalArgumentException(INVALID_PERIOD_MESSAGE);
            }
        }
        slots.add(slot);
        Collections.sort(slots);
    }

    public boolean removeSlot(TimeSlot slot) {
        return slots.remove(slot);
    }

    public boolean isEmpty() {
        return days.isEmpty() || slots.isEmpty();
    }

    /** Zero-based position of the slot in the daily order, or -1. */
    public int indexOf(TimeSlot slot) {
        return slots.indexOf(slot);
    }

    /**
     * True when a and b are neighbours in {@link #getSlots()}. Callers apply this only to two exams
     * on the same day; the last slot of one day and the first slot of the next day are never
     * consecutive (FR26).
     */
    public boolean areConsecutive(TimeSlot a, TimeSlot b) {
        int i = slots.indexOf(a);
        int j = slots.indexOf(b);
        return i >= 0 && j >= 0 && Math.abs(i - j) == 1;
    }

    /** Independent copy, used to give the background scheduler a stable snapshot. */
    public ExamPeriod copy() {
        return new ExamPeriod(days, slots);
    }
}
