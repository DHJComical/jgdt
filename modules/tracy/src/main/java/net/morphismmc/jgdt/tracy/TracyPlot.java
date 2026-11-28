package net.morphismmc.jgdt.tracy;

import java.util.Objects;

/**
 * Pre-interned Tracy plot handle for lock-free, zero-allocation hot-path metric emission.
 */
public final class TracyPlot {

    private final String name;
    private final long namePtr;

    TracyPlot(String name, long namePtr) {
        this.name = Objects.requireNonNull(name, "name");
        this.namePtr = namePtr;
    }

    public String getName() {
        return name;
    }

    public boolean isAvailable() {
        return namePtr != 0L;
    }

    public void set(double value) {
        if (namePtr != 0L) {
            TracyNatives.nativePlotDoublePtr(namePtr, value);
        }
    }

    public void set(float value) {
        if (namePtr != 0L) {
            TracyNatives.nativePlotFloatPtr(namePtr, value);
        }
    }

    public void set(long value) {
        if (namePtr != 0L) {
            TracyNatives.nativePlotLongPtr(namePtr, value);
        }
    }

    public void configure(PlotFormat format, boolean step, boolean fill, int rgbColor) {
        Objects.requireNonNull(format, "format");
        if (namePtr != 0L) {
            TracyNatives.nativePlotConfigPtr(namePtr, format.nativeValue(), step, fill, rgbColor);
        }
    }
}
