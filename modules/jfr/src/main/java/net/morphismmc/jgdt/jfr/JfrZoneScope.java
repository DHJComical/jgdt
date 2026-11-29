package net.morphismmc.jgdt.jfr;

/**
 * Try-with-resources scope representing an active {@code jgdt.Zone} JFR event.
 */
public final class JfrZoneScope implements AutoCloseable {

    public static final JfrZoneScope NO_OP = new JfrZoneScope(null);

    private final JfrZoneToken token;
    private boolean closed;

    JfrZoneScope(JfrZoneToken token) {
        this.token = token;
    }

    public boolean isActive() {
        return token != null && !closed;
    }

    @Override
    public void close() {
        if (token != null && !closed) {
            closed = true;
            token.endZone();
        }
    }
}
