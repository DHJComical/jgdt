package net.morphismmc.jgdt.tracy;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracy lockable context wrapper for tracking lock contention.
 */
public final class TracyLock implements AutoCloseable {

    private final long lockPtr;
    private final AtomicBoolean terminated = new AtomicBoolean(false);

    TracyLock(long lockPtr) {
        this.lockPtr = lockPtr;
    }

    public boolean isAvailable() {
        return lockPtr != 0L && !terminated.get();
    }

    public boolean beforeLock() {
        if (!isAvailable()) {
            return false;
        }
        return TracyNatives.nativeLockBeforeLock(lockPtr);
    }

    public void afterLock() {
        if (isAvailable()) {
            TracyNatives.nativeLockAfterLock(lockPtr);
        }
    }

    public void beforeUnlock() {
        if (isAvailable()) {
            TracyNatives.nativeLockBeforeUnlock(lockPtr);
        }
    }

    public void afterTryLock(boolean acquired) {
        if (isAvailable()) {
            TracyNatives.nativeLockAfterTryLock(lockPtr, acquired);
        }
    }

    public void setCustomName(String name) {
        if (isAvailable() && name != null) {
            TracyNatives.nativeLockCustomName(lockPtr, name);
        }
    }

    @Override
    public void close() {
        if (lockPtr != 0L && terminated.compareAndSet(false, true)) {
            TracyNatives.nativeLockTerminate(lockPtr);
        }
    }
}
