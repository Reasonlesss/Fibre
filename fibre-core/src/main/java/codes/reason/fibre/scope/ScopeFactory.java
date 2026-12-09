package codes.reason.fibre.scope;

import codes.reason.fibre.Fibre;
import codes.reason.fibre.scope.identity.Identity;
import codes.reason.fibre.plugin.ScopePlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class ScopeFactory {

    private ScopeFactory() {}

    @SuppressWarnings("unchecked")
    static Scope create(@Nullable Scope parent, Class<?> type, Consumer<? super ScopeOptions> configure) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(configure, "options must not be null");
        ScopeType scopeType = ScopeType.of(type);

        ScopeOptions options = new ScopeOptions();
        configure.accept(options);
        options.end();

        ScopeBuilder builder = new ScopeBuilder(parent, options.handle());
        options.bindings().forEach((identity, value) -> builder.bind((Identity<Object>) identity, value));

        List<ScopePlugin> plugins = plugins(parent, options.plugins());
        // only looked up when there are plugins, so a scope without any doesn't need Fibre running
        @Nullable Fibre fibre = plugins.isEmpty() ? null : Fibre.get();
        ScopeInject inject = new ScopeInject(builder);
        for (ScopePlugin plugin : plugins) {
            try {
                plugin.inject(Objects.requireNonNull(fibre), inject);
            } catch (Throwable t) {
                inject.end();
                throw new IllegalStateException("Failed to inject plugin %s".formatted(plugin), t);
            }
        }
        inject.end();

        scopeType.apply(builder);
        Scope scope = builder.build(plugins);

        ScopeSetup setup = new ScopeSetup(scope);
        for (ScopePlugin plugin : plugins) {
            try {
                plugin.setup(Objects.requireNonNull(fibre), setup);
            } catch (Throwable t) {
                setup.end();
                // the scope is never entered, so this only closes what the earlier plugins attached
                throw closeAfter(scope, new IllegalStateException("Failed to set up plugin %s".formatted(plugin), t));
            }
        }
        setup.end();

        // before entering, so @Enter methods can already use it
        scope.handle.set(scope);
        // every lifecycle is configured before any is entered, so whatever uses something can set it up before it starts
        for (ScopeLifecycle lifecycle : scope.lifecycles) {
            for (Runnable method : lifecycle.configure()) {
                try {
                    method.run();
                } catch (Throwable t) {
                    throw closeAfter(scope, new IllegalStateException("Failed to configure scope", t));
                }
            }
        }
        // a lifecycle counts as entered as soon as it starts, so its exits run even if one of its enters fails or
        // closes the scope; once the scope is closed, nothing further is entered
        entering:
        for (ScopeLifecycle lifecycle : scope.lifecycles) {
            if (scope.isClosed()) {
                break;
            }
            scope.entered++;
            for (Runnable method : lifecycle.enter()) {
                try {
                    method.run();
                } catch (Throwable t) {
                    throw closeAfter(scope, new IllegalStateException("Failed to enter scope", t));
                }
                if (scope.isClosed()) {
                    break entering;
                }
            }
        }
        return scope;
    }

    // parent plugins run first, and a plugin already inherited isn't run twice
    private static List<ScopePlugin> plugins(@Nullable Scope parent, List<ScopePlugin> own) {
        List<ScopePlugin> result = new ArrayList<>(parent != null ? parent.plugins : List.of());
        for (ScopePlugin plugin : own) {
            if (result.stream().noneMatch(existing -> existing == plugin)) {
                result.add(plugin);
            }
        }
        return result;
    }

    private static IllegalStateException closeAfter(Scope scope, IllegalStateException exception) {
        try {
            scope.close();
        } catch (Exception e) {
            exception.addSuppressed(e);
        }
        return exception;
    }
}
