package codes.reason.fibre.builtin.state;

import codes.reason.fibre.scope.ScopeOptions;
import java.util.Objects;
import java.util.function.Consumer;
import org.jspecify.annotations.NullMarked;

// the state a @Transition moves to, and what's bound in its scope
@NullMarked
public record Next<T>(Class<? extends T> type, Consumer<? super ScopeOptions> options) {

    public Next {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(options, "options must not be null");
    }

    public static <T> Next<T> to(Class<? extends T> type) {
        return new Next<>(type, options -> {});
    }

    // the data is bound as its own class, as with State#set(Class, Object)
    @SuppressWarnings("unchecked")
    public static <T, D> Next<T> to(Class<? extends T> type, D data) {
        Objects.requireNonNull(data, "data must not be null");
        return new Next<>(type, options -> options.bind((Class<D>) data.getClass(), data));
    }

    public static <T> Next<T> to(Class<? extends T> type, Consumer<? super ScopeOptions> options) {
        return new Next<>(type, options);
    }

}
