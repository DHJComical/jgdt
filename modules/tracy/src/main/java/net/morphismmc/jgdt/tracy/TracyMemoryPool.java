package net.morphismmc.jgdt.tracy;

import java.util.Objects;

/**
 * Pre-interned Tracy named memory pool handle for zero-allocation alloc/free tracking.
 */
public final class TracyMemoryPool {

    private final String name;
    private final long namePtr;

    TracyMemoryPool(String name, long namePtr) {
        this.name = Objects.requireNonNull(name, "name");
        this.namePtr = namePtr;
    }

    public String getName() {
        return name;
    }

    public boolean isAvailable() {
        return namePtr != 0L;
    }

    public void alloc(long ptr, long size) {
        if (namePtr != 0L && ptr != 0L && size >= 0L) {
            TracyNatives.nativeMemoryAllocNamedPtr(ptr, size, namePtr);
        }
    }

    public void free(long ptr) {
        if (namePtr != 0L && ptr != 0L) {
            TracyNatives.nativeMemoryFreeNamedPtr(ptr, namePtr);
        }
    }

    public void discard() {
        if (namePtr != 0L) {
            TracyNatives.nativeMemoryDiscardPtr(namePtr);
        }
    }
}
