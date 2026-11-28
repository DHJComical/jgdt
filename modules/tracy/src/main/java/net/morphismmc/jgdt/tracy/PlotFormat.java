package net.morphismmc.jgdt.tracy;

/**
 * Plot formatting modes supported by Tracy.
 */
public enum PlotFormat {
    NUMBER(0),
    MEMORY(1),
    PERCENTAGE(2),
    WATT(3);

    private final int nativeValue;

    PlotFormat(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public int nativeValue() {
        return nativeValue;
    }
}
