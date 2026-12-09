package examscheduler.domain;

import java.time.LocalDate;
import java.util.Objects;

/** One examination date. Immutable; compares by date. */
public final class ExamDay implements Comparable<ExamDay> {

    private final LocalDate date;

    public ExamDay(LocalDate date) {
        this.date = Objects.requireNonNull(date, "date");
    }

    public LocalDate getDate() {
        return date;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof ExamDay d && date.equals(d.date));
    }

    @Override
    public int hashCode() {
        return date.hashCode();
    }

    @Override
    public int compareTo(ExamDay other) {
        return date.compareTo(other.date);
    }

    @Override
    public String toString() {
        return date.toString();
    }
}
