package net.morphismmc.jgdt.itt;

/**
 * Try-with-resources scope managing {@code __itt_frame_begin_v3} and {@code __itt_frame_end_v3}.
 */
public final class IttFrameScope implements AutoCloseable {

    static final IttFrameScope NO_OP = new IttFrameScope(0L, false);

    private final long domainHandle;
    private final boolean active;
    private boolean closed;

    IttFrameScope(long domainHandle, boolean active) {
        this.domainHandle = domainHandle;
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (active && domainHandle != 0L) {
                IttNatives.nativeFrameEnd(domainHandle);
            }
        }
    }
}
