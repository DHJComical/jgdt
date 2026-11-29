package net.morphismmc.jgdt.jfr;

/**
 * Pure-Java Multi-Release binding for JDK Flight Recorder ({@code jdk.jfr}).
 *
 * <p>On Java 11+ runtimes where JFR is available, {@link #get()} returns a live implementation
 * emitting custom {@code jgdt.*} JFR events that correlate graphics zones, marks, frames, and
 * plots directly with JVM GC pauses, JIT compilations, safepoints, and allocations in JDK Mission
 * Control. On Java 8–10 or runtimes without JFR, {@link #get()} returns a zero-overhead no-op
 * instance ({@link #isAvailable()} == {@code false}).</p>
 */
public interface Jfr {

    /**
     * Returns the runtime {@link Jfr} instance (active on Java 11+ with JFR available,
     * no-op otherwise).
     */
    static Jfr get() {
        return JfrRuntime.get();
    }

    /**
     * Returns the shared no-op {@link Jfr} singleton.
     */
    static Jfr noOp() {
        return NoOpJfr.INSTANCE;
    }

    /**
     * Returns {@code true} if JDK Flight Recorder is available on this JVM.
     */
    boolean isAvailable();

    /**
     * Returns {@code true} if at least one JFR recording is currently running.
     */
    boolean isRecording();

    /**
     * Begins a scoped JFR zone event ({@code jgdt.Zone}) if enabled by an active recording.
     *
     * @param name zone name (no-op if {@code null})
     * @param argbColor ARGB color tag recorded as event metadata
     * @return a try-with-resources scope, or {@link JfrZoneScope#NO_OP} when not recording
     */
    JfrZoneScope zone(String name, int argbColor);

    /**
     * Begins a scoped JFR zone event ({@code jgdt.Zone}) with default color {@code 0}.
     */
    default JfrZoneScope zone(String name) {
        return zone(name, 0);
    }

    /**
     * Emits an instantaneous marker event ({@code jgdt.Mark}) if enabled by an active recording.
     */
    void mark(String name, int argbColor);

    /**
     * Emits an instantaneous marker event ({@code jgdt.Mark}) with default color {@code 0}.
     */
    default void mark(String name) {
        mark(name, 0);
    }

    /**
     * Marks a frame boundary by emitting {@code jgdt.Frame} with a monotonic frame index.
     */
    void frameMark();

    /**
     * Emits a floating-point plot sample ({@code jgdt.PlotDouble}) if enabled.
     */
    void plot(String name, double value);

    /**
     * Emits an integer plot sample ({@code jgdt.PlotLong}) if enabled.
     */
    void plot(String name, long value);
}
