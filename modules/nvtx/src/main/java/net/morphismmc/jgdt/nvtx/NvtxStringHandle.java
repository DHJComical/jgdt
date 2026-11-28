package net.morphismmc.jgdt.nvtx;

/**
 * Pre-registered string handle inside an {@link NvtxDomain} for zero-allocation hot paths.
 */
public final class NvtxStringHandle {

    private final long handle;

    NvtxStringHandle(long handle) {
        this.handle = handle;
    }

    long nativeHandle() {
        return handle;
    }

    public boolean isValid() {
        return handle != 0L;
    }
}
