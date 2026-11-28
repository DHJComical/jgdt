package net.morphismmc.jgdt.itt;

/**
 * Counter data types defined by {@code __itt_metadata_type}.
 */
public enum IttCounterType {
    U64(1),
    S64(2),
    U32(3),
    S32(4),
    U16(5),
    S16(6),
    FLOAT(7),
    DOUBLE(8);

    private final int nativeValue;

    IttCounterType(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public int nativeValue() {
        return nativeValue;
    }
}
