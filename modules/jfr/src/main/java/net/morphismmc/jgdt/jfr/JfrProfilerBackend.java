package net.morphismmc.jgdt.jfr;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for JDK Flight Recorder ({@code jdk.jfr}), auto-discovered by
 * the optional {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class JfrProfilerBackend implements ProfilerBackend {

    private final Jfr jfr = Jfr.get();

    @Override
    public String getName() {
        return "jfr";
    }

    @Override
    public boolean isAvailable() {
        return jfr.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        JfrZoneScope scope = jfr.zone(name, argbColor);
        return scope.isActive() ? scope : null;
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof JfrZoneScope) {
            ((JfrZoneScope) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        jfr.mark(name, argbColor);
    }

    @Override
    public void frameMark() {
        jfr.frameMark();
    }

    @Override
    public void plot(String name, double value) {
        jfr.plot(name, value);
    }

    @Override
    public void plot(String name, long value) {
        jfr.plot(name, value);
    }

    @Override
    public void setThreadName(String name) {}
}
