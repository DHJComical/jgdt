package net.morphismmc.jgdt.pix;

import net.morphismmc.jgdt.profiler.ProfilerBackend;

/**
 * {@link ProfilerBackend} provider for PIX, auto-discovered by the optional
 * {@code jgdt-profiler} aggregator via {@link java.util.ServiceLoader}.
 */
public final class PixProfilerBackend implements ProfilerBackend {

    private final Pix pix = Pix.attach();

    @Override
    public String getName() {
        return "pix";
    }

    @Override
    public boolean isAvailable() {
        return pix.isAvailable();
    }

    @Override
    public Object pushZone(String name, int argbColor) {
        long color = argbColor != 0 ? (argbColor & 0xFFFFFFFFL) : Pix.rgb(255, 255, 255);
        return pix.event(color, name);
    }

    @Override
    public void popZone(Object token) {
        if (token instanceof PixEventScope) {
            ((PixEventScope) token).close();
        }
    }

    @Override
    public void mark(String name, int argbColor) {
        long color = argbColor != 0 ? (argbColor & 0xFFFFFFFFL) : Pix.rgb(255, 255, 255);
        pix.setMarker(color, name);
    }

    @Override
    public void frameMark() {}

    @Override
    public void plot(String name, double value) {
        pix.reportCounter(name, (float) value);
    }

    @Override
    public void plot(String name, long value) {
        pix.reportCounter(name, (float) value);
    }

    @Override
    public void setThreadName(String name) {}
}
