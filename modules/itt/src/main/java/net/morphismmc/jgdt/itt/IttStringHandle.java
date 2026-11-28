package net.morphismmc.jgdt.itt;

/**
 * Pre-registered Intel ITT string handle.
 */
public final class IttStringHandle {

    private final long handle;

    IttStringHandle(long handle) {
        this.handle = handle;
    }

    public boolean isValid() {
        return handle != 0L;
    }

    long nativeHandle() {
        return handle;
    }
}
