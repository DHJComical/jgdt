package net.morphismmc.jgdt.itt;

/**
 * Marker scopes defined by {@code __itt_scope}.
 */
public enum IttScope {
    UNKNOWN(0),
    GLOBAL(1),
    TRACK_GROUP(2),
    TRACK(3),
    TASK(4),
    MARKER(5);

    private final int nativeValue;

    IttScope(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public int nativeValue() {
        return nativeValue;
    }
}
