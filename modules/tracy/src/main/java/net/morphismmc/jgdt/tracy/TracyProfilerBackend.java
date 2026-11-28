package net.morphismmc.jgdt.tracy;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for Tracy, auto-discovered by the optional
 * {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class TracyProfilerBackend implements ProfilerBackend {

    @Override
    public String getName() {
        return "tracy";
    }

    @Override
    public boolean isAvailable() {
        return Tracy.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        return Tracy.zone(name, argbColor & 0x00FFFFFF);
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof ZoneScope) {
            ((ZoneScope) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        Tracy.message(name, argbColor & 0x00FFFFFF);
    }

    @Override
    public void frameMark() {
        Tracy.frameMark();
    }

    @Override
    public void plot(String name, double value) {
        Tracy.plot(name, value);
    }

    @Override
    public void plot(String name, long value) {
        Tracy.plot(name, value);
    }

    @Override
    public void setThreadName(String name) {
        Tracy.setThreadName(name);
    }
}
