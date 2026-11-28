package net.morphismmc.jgdt.nvtx;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for NVTX, auto-discovered by the optional
 * {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class NvtxProfilerBackend implements ProfilerBackend {

    @Override
    public String getName() {
        return "nvtx";
    }

    @Override
    public boolean isAvailable() {
        return Nvtx.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        return Nvtx.range(name, argbColor);
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof NvtxRange) {
            ((NvtxRange) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        Nvtx.mark(name, argbColor);
    }

    @Override
    public void frameMark() {}

    @Override
    public void plot(String name, double value) {}

    @Override
    public void plot(String name, long value) {}

    @Override
    public void setThreadName(String name) {
        Nvtx.nameCurrentThread(name);
    }
}
