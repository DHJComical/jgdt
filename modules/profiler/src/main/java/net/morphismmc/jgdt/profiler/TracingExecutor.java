package net.morphismmc.jgdt.profiler;

import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * {@link Executor} wrapper that automatically instruments every submitted task with a
 * {@link ProfileScope} fanned out to all active {@link Profiler} backends.
 */
public final class TracingExecutor implements Executor {

    private final Executor delegate;
    private final String zoneName;
    private final int rgbColor;

    private TracingExecutor(Executor delegate, String zoneName, int rgbColor) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.zoneName = zoneName;
        this.rgbColor = rgbColor;
    }

    public static TracingExecutor wrap(Executor delegate, String zoneName) {
        return wrap(delegate, zoneName, 0);
    }

    public static TracingExecutor wrap(Executor delegate, String zoneName, int rgbColor) {
        Objects.requireNonNull(zoneName, "zoneName");
        return new TracingExecutor(delegate, zoneName, rgbColor);
    }

    @Override
    public void execute(final Runnable command) {
        Objects.requireNonNull(command, "command");
        delegate.execute(new Runnable() {
            @Override
            public void run() {
                try (ProfileScope ignored = Profiler.zone(zoneName, rgbColor)) {
                    command.run();
                }
            }
        });
    }
}
