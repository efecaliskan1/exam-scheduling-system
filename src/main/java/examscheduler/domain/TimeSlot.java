package examscheduler.domain;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Comparator;
import java.util.Objects;

/** A daily time slot [start, end). The same slots are used on every exam day. Immutable. */
public final class TimeSlot implements Comparable<TimeSlot> {

    /** Strict HH:mm: rejects values such as 24:00 or 9:5 instead of silently adjusting them. */
    public static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private static final Comparator<TimeSlot> ORDER =
            Comparator.comparing(TimeSlot::getStart).thenComparing(TimeSlot::getEnd);

    private final LocalTime start;
    private final LocalTime end;

    public TimeSlot(LocalTime start, LocalTime end) {
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be later than start time.");
        }
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /** True when the two intervals share any time. Adjacent intervals (10:00-11:00, 11:00-12:00) do not overlap. */
    public boolean overlaps(TimeSlot other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof TimeSlot t && start.equals(t.start) && end.equals(t.end));
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    @Override
    public int compareTo(TimeSlot other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return start.format(FORMAT) + "-" + end.format(FORMAT);
    }
}
