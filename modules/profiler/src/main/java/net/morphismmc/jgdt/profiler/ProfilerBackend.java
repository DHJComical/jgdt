package net.morphismmc.jgdt.profiler;

/**
 * Backend SPI implemented by jgdt profiler adapters or user-provided backends.
 */
public interface ProfilerBackend {

    String getName();

    boolean isAvailable();

    Object pushZone(String name, int argbColor);

    void popZone(Object token);

    void mark(String name, int argbColor);

    void frameMark();

    void plot(String name, double value);

    void plot(String name, long value);

    void setThreadName(String name);
}
