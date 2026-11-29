package net.morphismmc.jgdt.nvtx;

/**
 * Try-with-resources scope for an NVTX thread-local pushed range.
 */
public final class NvtxRange implements AutoCloseable {

    static final NvtxRange NO_OP = new NvtxRange(null, false);

    // Null for thread-local (implicit domain) ranges; domain ranges delegate
    // the pop so a destroyed domain can never be dereferenced here.
    private final ActiveNvtxDomain domain;
    private final boolean active;
    private boolean closed;

    NvtxRange(ActiveNvtxDomain domain, boolean active) {
        this.domain = domain;
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void close() {
        if (!closed && active) {
            closed = true;
            if (domain == null) {
                NvtxNatives.nativeRangePop();
            } else {
                domain.popRange();
            }
        }
    }
}
