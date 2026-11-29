package net.morphismmc.jgdt.itt;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Intel ITT counter wrapper supporting U64/S64/DOUBLE updates.
 */
public final class IttCounter implements AutoCloseable {

    private static final int CLOSED = 1 << 30;

    private final long handle;
    private final IttCounterType type;
    // High bit = closed; low bits = in-flight native calls. close() sets the
    // flag and drains in-flight callers so the handle is never destroyed
    // while another thread is still inside a native call.
    private final AtomicInteger refs = new AtomicInteger(0);

    IttCounter(long handle, IttCounterType type) {
        this.handle = handle;
        this.type = type;
    }

    private boolean enter() {
        while (true) {
            int r = refs.get();
            if ((r & CLOSED) != 0) {
                return false;
            }
            if (refs.compareAndSet(r, r + 1)) {
                return true;
            }
        }
    }

    public boolean isAvailable() {
        return handle != 0L && (refs.get() & CLOSED) == 0;
    }

    public void setValue(long value) {
        if (handle != 0L && enter()) {
            try {
                IttNatives.nativeCounterSetLong(handle, type.nativeValue(), value);
            } finally {
                refs.decrementAndGet();
            }
        }
    }

    public void setValue(double value) {
        if (handle != 0L && enter()) {
            try {
                IttNatives.nativeCounterSetDouble(handle, type.nativeValue(), value);
            } finally {
                refs.decrementAndGet();
            }
        }
    }

    public void increment(long delta) {
        if (handle != 0L && delta >= 0L && enter()) {
            try {
                IttNatives.nativeCounterIncDelta(handle, delta);
            } finally {
                refs.decrementAndGet();
            }
        }
    }

    public void decrement(long delta) {
        if (handle != 0L && delta >= 0L && enter()) {
            try {
                IttNatives.nativeCounterDecDelta(handle, delta);
            } finally {
                refs.decrementAndGet();
            }
        }
    }

    @Override
    public void close() {
        while (true) {
            int r = refs.get();
            if ((r & CLOSED) != 0) {
                return;
            }
            if (refs.compareAndSet(r, r | CLOSED)) {
                while ((refs.get() & ~CLOSED) != 0) {
                    Thread.yield();
                }
                if (handle != 0L) {
                    IttNatives.nativeCounterDestroy(handle);
                }
                return;
            }
        }
    }
}
