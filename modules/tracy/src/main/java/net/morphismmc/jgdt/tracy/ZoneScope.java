package net.morphismmc.jgdt.tracy;

/**
 * Try-with-resources CPU Zone handle returned by {@link Tracy#zone}.
 */
public final class ZoneScope implements AutoCloseable {

    static final ZoneScope NO_OP = new ZoneScope(0, false, 0L);

    private final int id;
    private final boolean active;
    private final long connectionId;
    private boolean closed;

    ZoneScope(int id, boolean active, long connectionId) {
        this.id = id;
        this.active = active;
        this.connectionId = connectionId;
    }

    public boolean isActive() {
        return active;
    }

    public ZoneScope text(String text) {
        if (active && !closed && text != null) {
            TracyNatives.nativeZoneText(id, true, connectionId, text);
        }
        return this;
    }

    public ZoneScope name(String name) {
        if (active && !closed && name != null) {
            TracyNatives.nativeZoneName(id, true, connectionId, name);
        }
        return this;
    }

    public ZoneScope color(int rgbColor) {
        if (active && !closed) {
            TracyNatives.nativeZoneColor(id, true, connectionId, rgbColor);
        }
        return this;
    }

    public ZoneScope value(long value) {
        if (active && !closed) {
            TracyNatives.nativeZoneValue(id, true, connectionId, value);
        }
        return this;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (active) {
                TracyNatives.nativeZoneEnd(id, true, connectionId);
            }
        }
    }
}
