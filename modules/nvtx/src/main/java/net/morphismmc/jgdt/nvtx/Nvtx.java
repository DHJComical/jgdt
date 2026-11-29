package net.morphismmc.jgdt.nvtx;

import java.util.Objects;

/**
 * Java 8+ bindings for NVIDIA Tools Extension (NVTX3) instrumentation used by NVIDIA Nsight Systems.
 */
public final class Nvtx {

    /**
     * System property specifying a custom NVTX injection library path ({@code NVTX_INJECTION64_PATH}).
     */
    public static final String NVTX_PATH_PROPERTY = "jgdt.nvtx.path";

    private Nvtx() {}

    public static boolean isAvailable() {
        return NvtxNatives.ensureLoaded();
    }

    public static boolean isFfmActive() {
        return NvtxNatives.ensureLoaded() && NvtxNatives.isFfmActive();
    }

    public static NvtxDomain domain(String name) {
        Objects.requireNonNull(name, "name");
        if (!NvtxNatives.ensureLoaded()) {
            return new NoOpNvtxDomain(name);
        }
        long handle = NvtxNatives.nativeDomainCreate(name);
        return handle != 0L ? new ActiveNvtxDomain(name, handle) : new NoOpNvtxDomain(name);
    }

    public static int pushRange(String message) {
        return pushRange(message, NvtxColors.NONE, 0);
    }

    public static int pushRange(String message, int argbColor) {
        return pushRange(message, argbColor, 0);
    }

    public static int pushRange(String message, int argbColor, int category) {
        if (!NvtxNatives.ensureLoaded()) {
            return -1;
        }
        return NvtxNatives.nativeRangePush(message, argbColor, category);
    }

    public static int popRange() {
        if (!NvtxNatives.ensureLoaded()) {
            return -1;
        }
        return NvtxNatives.nativeRangePop();
    }

    public static NvtxRange range(String message) {
        return range(message, NvtxColors.NONE, 0);
    }

    public static NvtxRange range(String message, int argbColor) {
        return range(message, argbColor, 0);
    }

    public static NvtxRange range(String message, int argbColor, int category) {
        if (!NvtxNatives.ensureLoaded()) {
            return NvtxRange.NO_OP;
        }
        int rc = NvtxNatives.nativeRangePush(message, argbColor, category);
        return rc < 0 ? NvtxRange.NO_OP : new NvtxRange(null, true);
    }

    public static long startRange(String message) {
        return startRange(message, NvtxColors.NONE, 0);
    }

    public static long startRange(String message, int argbColor, int category) {
        if (!NvtxNatives.ensureLoaded()) {
            return 0L;
        }
        return NvtxNatives.nativeRangeStart(message, argbColor, category);
    }

    public static void endRange(long rangeId) {
        if (rangeId != 0L && NvtxNatives.ensureLoaded()) {
            NvtxNatives.nativeRangeEnd(rangeId);
        }
    }

    public static void mark(String message) {
        mark(message, NvtxColors.NONE, 0);
    }

    public static void mark(String message, int argbColor) {
        mark(message, argbColor, 0);
    }

    public static void mark(String message, int argbColor, int category) {
        if (NvtxNatives.ensureLoaded()) {
            NvtxNatives.nativeMark(message, argbColor, category);
        }
    }

    public static void nameCategory(int category, String name) {
        if (name != null && NvtxNatives.ensureLoaded()) {
            NvtxNatives.nativeNameCategory(category, name);
        }
    }

    public static void nameCurrentThread(String name) {
        if (name != null && NvtxNatives.ensureLoaded()) {
            NvtxNatives.nativeNameCurrentThread(name);
        }
    }
}
