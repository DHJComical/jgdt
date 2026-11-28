package net.morphismmc.jgdt.nvtx;

/**
 * Try-with-resources scope for an NVTX thread-local pushed range.
 */
public final class NvtxRange implements AutoCloseable {

    static final NvtxRange NO_OP = new NvtxRange(0L, false);

    private final long domainHandle;
    private final boolean active;
    private boolean closed;

    NvtxRange(long domainHandle, boolean active) {
        this.domainHandle = domainHandle;
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void close() {
        if (!closed && active) {
            closed = true;
            if (domainHandle == 0L) {
                NvtxNatives.nativeRangePop();
            } else {
                NvtxNatives.nativeDomainRangePop(domainHandle);
            }
        }
    }
}
