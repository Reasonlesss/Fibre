package codes.reason.fibre.scope;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayDeque;
import java.util.Deque;
import org.jspecify.annotations.NullMarked;

// a @Game or @Scoped class, built through the static scope method of its generated _Managed class
@NullMarked
final class ScopeType {

    private static final ClassValue<ScopeType> TYPES = new ClassValue<>() {
        @Override
        protected ScopeType computeValue(Class<?> type) {
            return load(type);
        }
    };

    private final String name;
    private final MethodHandle scope;

    private ScopeType(String name, MethodHandle scope) {
        this.name = name;
        this.scope = scope;
    }

    static ScopeType of(Class<?> type) {
        return TYPES.get(type);
    }

    void apply(ScopeBuilder builder) {
        try {
            this.scope.invokeExact(builder);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException("Couldn't build %s".formatted(this.name), t);
        }
    }

    private static ScopeType load(Class<?> type) {
        String name = name(type);
        try {
            Class<?> managed = Class.forName(name, true, type.getClassLoader());
            MethodHandle scope = MethodHandles.publicLookup()
                    .findStatic(managed, "scope", MethodType.methodType(void.class, ScopeBuilder.class));
            return new ScopeType(name, scope);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new IllegalArgumentException("%s has no generated %s.scope, so it isn't a @Game or @Scoped class"
                    .formatted(type.getName(), name), e);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Couldn't access %s".formatted(name), e);
        }
    }

    private static String name(Class<?> type) {
        Deque<String> names = new ArrayDeque<>();
        for (Class<?> current = type; current != null; current = current.getEnclosingClass()) {
            names.addFirst(current.getSimpleName());
        }
        String packageName = type.getPackageName();
        String simpleName = String.join("_", names) + "_Managed";
        return packageName.isEmpty() ? simpleName : packageName + "." + simpleName;
    }

}
