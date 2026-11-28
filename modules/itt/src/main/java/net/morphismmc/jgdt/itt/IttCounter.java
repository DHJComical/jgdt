package net.morphismmc.jgdt.itt;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Intel ITT counter wrapper supporting U64/S64/DOUBLE updates.
 */
public final class IttCounter implements AutoCloseable {

    private final long handle;
    private final AtomicBoolean destroyed = new AtomicBoolean(false);

    IttCounter(long handle) {
        this.handle = handle;
    }

    public boolean isAvailable() {
        return handle != 0L && !destroyed.get();
    }

    public void setValue(long value) {
        if (isAvailable()) {
            IttNatives.nativeCounterSetLong(handle, value);
        }
    }

    public void setValue(double value) {
        if (isAvailable()) {
            IttNatives.nativeCounterSetDouble(handle, value);
        }
    }

    public void increment(long delta) {
        if (isAvailable() && delta >= 0L) {
            IttNatives.nativeCounterIncDelta(handle, delta);
        }
    }

    public void decrement(long delta) {
        if (isAvailable() && delta >= 0L) {
            IttNatives.nativeCounterDecDelta(handle, delta);
        }
    }

    @Override
    public void close() {
        if (handle != 0L && destroyed.compareAndSet(false, true)) {
            IttNatives.nativeCounterDestroy(handle);
        }
    }
}
