package net.morphismmc.jgdt.tracy;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracy shared (read/write) lockable context wrapper.
 */
public final class TracySharedLock implements AutoCloseable {

    private final long lockPtr;
    private final AtomicBoolean terminated = new AtomicBoolean(false);

    TracySharedLock(long lockPtr) {
        this.lockPtr = lockPtr;
    }

    public boolean isAvailable() {
        return lockPtr != 0L && !terminated.get();
    }

    public boolean beforeLock() {
        return isAvailable() && TracyNatives.nativeSharedLockBeforeLock(lockPtr);
    }

    public void afterLock() {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockAfterLock(lockPtr);
        }
    }

    public void beforeUnlock() {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockBeforeUnlock(lockPtr);
        }
    }

    public void afterTryLock(boolean acquired) {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockAfterTryLock(lockPtr, acquired);
        }
    }

    public boolean beforeSharedLock() {
        return isAvailable() && TracyNatives.nativeSharedLockBeforeSharedLock(lockPtr);
    }

    public void afterSharedLock() {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockAfterSharedLock(lockPtr);
        }
    }

    public void beforeSharedUnlock() {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockBeforeSharedUnlock(lockPtr);
        }
    }

    public void afterTrySharedLock(boolean acquired) {
        if (isAvailable()) {
            TracyNatives.nativeSharedLockAfterTrySharedLock(lockPtr, acquired);
        }
    }

    public void setCustomName(String name) {
        if (isAvailable() && name != null) {
            TracyNatives.nativeSharedLockCustomName(lockPtr, name);
        }
    }

    @Override
    public void close() {
        if (lockPtr != 0L && terminated.compareAndSet(false, true)) {
            TracyNatives.nativeSharedLockTerminate(lockPtr);
        }
    }
}
