package net.morphismmc.jgdt.signpost;

/**
 * Try-with-resources scope representing an active {@code os_signpost} interval.
 */
public final class SignpostIntervalScope implements AutoCloseable {

    public static final SignpostIntervalScope NO_OP = new SignpostIntervalScope(null, Signpost.INVALID_ID, null);

    private final Signpost signpost;
    private final long id;
    private final String message;
    private boolean closed;

    SignpostIntervalScope(Signpost signpost, long id, String message) {
        this.signpost = signpost;
        this.id = id;
        this.message = message;
    }

    public boolean isActive() {
        return signpost != null && id != Signpost.INVALID_ID && !closed;
    }

    public long getId() {
        return id;
    }

    @Override
    public void close() {
        if (signpost != null && id != Signpost.INVALID_ID && !closed) {
            closed = true;
            signpost.endInterval(id, message);
        }
    }
}
