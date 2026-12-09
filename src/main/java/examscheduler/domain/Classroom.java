package examscheduler.domain;

/** A classroom with a positive seating capacity. Immutable; equality uses the name. */
public final class Classroom implements Comparable<Classroom> {

    private final String name;
    private final int capacity;

    public Classroom(String name, int capacity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Classroom name must not be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Classroom capacity must be positive.");
        }
        this.name = name;
        this.capacity = capacity;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Classroom c && name.equals(c.name));
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public int compareTo(Classroom other) {
        return name.compareTo(other.name);
    }

    @Override
    public String toString() {
        return name;
    }
}
