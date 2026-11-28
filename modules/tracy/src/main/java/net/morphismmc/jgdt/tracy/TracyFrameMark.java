package net.morphismmc.jgdt.tracy;

import java.util.Objects;

/**
 * Pre-interned named frame mark handle for continuous or discontinuous Tracy frames.
 */
public final class TracyFrameMark {

    private final String name;
    private final long namePtr;

    TracyFrameMark(String name, long namePtr) {
        this.name = Objects.requireNonNull(name, "name");
        this.namePtr = namePtr;
    }

    public String getName() {
        return name;
    }

    public boolean isAvailable() {
        return namePtr != 0L;
    }

    public void mark() {
        if (namePtr != 0L) {
            TracyNatives.nativeFrameMarkPtr(namePtr);
        }
    }

    public void start() {
        if (namePtr != 0L) {
            TracyNatives.nativeFrameMarkStartPtr(namePtr);
        }
    }

    public void end() {
        if (namePtr != 0L) {
            TracyNatives.nativeFrameMarkEndPtr(namePtr);
        }
    }

    public AutoCloseable scope() {
        if (namePtr == 0L) {
            return () -> {};
        }
        start();
        return new AutoCloseable() {
            private boolean closed;

            @Override
            public void close() {
                if (!closed) {
                    closed = true;
                    end();
                }
            }
        };
    }
}
