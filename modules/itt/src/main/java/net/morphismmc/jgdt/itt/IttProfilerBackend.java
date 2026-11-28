package net.morphismmc.jgdt.itt;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for ITT, auto-discovered by the optional
 * {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class IttProfilerBackend implements ProfilerBackend {

    private final IttDomain domain = Itt.domain("jgdt.profiler");

    @Override
    public String getName() {
        return "itt";
    }

    @Override
    public boolean isAvailable() {
        return Itt.isAvailable() && domain.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        return domain.task(name);
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof IttTaskScope) {
            ((IttTaskScope) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        domain.marker(name, IttScope.TASK);
    }

    @Override
    public void frameMark() {
        domain.endFrame();
        domain.beginFrame();
    }

    @Override
    public void plot(String name, double value) {}

    @Override
    public void plot(String name, long value) {}

    @Override
    public void setThreadName(String name) {
        Itt.setThreadName(name);
    }
}
