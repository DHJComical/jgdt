package net.morphismmc.jgdt.signpost;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for Apple {@code os_signpost}, auto-discovered by the optional
 * {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class SignpostProfilerBackend implements ProfilerBackend {

    private final Signpost signpost = Signpost.defaultLog();

    @Override
    public String getName() {
        return "signpost";
    }

    @Override
    public boolean isAvailable() {
        return signpost.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        SignpostIntervalScope scope = signpost.interval(name);
        return scope.isActive() ? scope : null;
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof SignpostIntervalScope) {
            ((SignpostIntervalScope) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        signpost.emitEvent(name);
    }

    @Override
    public void frameMark() {
        signpost.frameMark();
    }

    @Override
    public void plot(String name, double value) {
        signpost.plot(name, value);
    }

    @Override
    public void plot(String name, long value) {
        signpost.plot(name, value);
    }

    @Override
    public void setThreadName(String name) {}
}
