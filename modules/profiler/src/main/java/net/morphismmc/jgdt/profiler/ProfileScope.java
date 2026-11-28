package net.morphismmc.jgdt.profiler;

/**
 * Try-with-resources zone scope managing entry and exit across one or more {@link ProfilerBackend}s.
 */
public final class ProfileScope implements AutoCloseable {

    static final ProfileScope NO_OP = new ProfileScope(null, null, null, null);

    private final ProfilerBackend singleBackend;
    private final Object singleToken;
    private final ProfilerBackend[] multiBackends;
    private final Object[] multiTokens;
    private boolean closed;

    ProfileScope(
            ProfilerBackend singleBackend, Object singleToken, ProfilerBackend[] multiBackends, Object[] multiTokens) {
        this.singleBackend = singleBackend;
        this.singleToken = singleToken;
        this.multiBackends = multiBackends;
        this.multiTokens = multiTokens;
    }

    public boolean isActive() {
        return singleBackend != null || (multiBackends != null && multiBackends.length > 0);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (singleBackend != null) {
            singleBackend.popZone(singleToken);
        } else if (multiBackends != null) {
            Throwable first = null;
            for (int i = multiBackends.length - 1; i >= 0; i--) {
                try {
                    multiBackends[i].popZone(multiTokens[i]);
                } catch (Throwable t) {
                    if (first == null) {
                        first = t;
                    }
                }
            }
            if (first != null) {
                if (first instanceof RuntimeException) {
                    throw (RuntimeException) first;
                }
                if (first instanceof Error) {
                    throw (Error) first;
                }
                throw new RuntimeException("ProfilerBackend.popZone failed", first);
            }
        }
    }
}
