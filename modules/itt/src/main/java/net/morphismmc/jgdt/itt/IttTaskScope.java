package net.morphismmc.jgdt.itt;

/**
 * Try-with-resources scope managing {@code __itt_task_begin} and {@code __itt_task_end}.
 */
public final class IttTaskScope implements AutoCloseable {

    static final IttTaskScope NO_OP = new IttTaskScope(0L, false);

    private final long domainHandle;
    private final boolean active;
    private boolean closed;

    IttTaskScope(long domainHandle, boolean active) {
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
                IttNatives.nativeTaskEnd(domainHandle);
            }
        }
    }
}
