package net.morphismmc.jgdt.nvtx;

/**
 * Named NVTX3 instrumentation domain for isolating tool ranges, marks, categories, and registered strings.
 */
public interface NvtxDomain extends AutoCloseable {

    boolean isAvailable();

    String getName();

    int pushRange(String message);

    int pushRange(String message, int argbColor);

    int pushRange(String message, int argbColor, int category);

    int pushRange(NvtxStringHandle messageHandle, int argbColor, int category);

    int popRange();

    default NvtxRange range(String message) {
        return range(message, NvtxColors.NONE, 0);
    }

    default NvtxRange range(String message, int argbColor) {
        return range(message, argbColor, 0);
    }

    NvtxRange range(String message, int argbColor, int category);

    NvtxRange range(NvtxStringHandle messageHandle, int argbColor, int category);

    long startRange(String message);

    long startRange(String message, int argbColor, int category);

    void endRange(long rangeId);

    default void mark(String message) {
        mark(message, NvtxColors.NONE, 0);
    }

    default void mark(String message, int argbColor) {
        mark(message, argbColor, 0);
    }

    void mark(String message, int argbColor, int category);

    void mark(NvtxStringHandle messageHandle, int argbColor, int category);

    NvtxStringHandle registerString(String value);

    void nameCategory(int category, String name);

    @Override
    void close();
}
