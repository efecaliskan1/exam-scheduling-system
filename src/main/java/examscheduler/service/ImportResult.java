package examscheduler.service;

import java.util.List;
import java.util.Optional;

public final class ImportResult<T> {

    private final T data;
    private final List<String> errors;

    private ImportResult(T data, List<String> errors) {
        this.data = data;
        this.errors = List.copyOf(errors);
    }

    public static <T> ImportResult<T> success(T data) {
        return new ImportResult<>(data, List.of());
    }

    public static <T> ImportResult<T> failure(List<String> errors) {
        if (errors.isEmpty()) {
            throw new IllegalArgumentException("A failed import needs at least one error.");
        }
        return new ImportResult<>(null, errors);
    }

    public static <T> ImportResult<T> failure(String error) {
        return failure(List.of(error));
    }

    public boolean isSuccess() {
        return errors.isEmpty();
    }

    public Optional<T> getData() {
        return Optional.ofNullable(data);
    }

    public List<String> getErrors() {
        return errors;
    }
}
