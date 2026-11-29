package net.morphismmc.jgdt.tracy;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracy lockable context wrapper for tracking lock contention.
 */
public final class TracyLock implements AutoCloseable {

    private static final int CLOSED = 1 << 30;

    private final long lockPtr;
    // High bit = terminated; low bits = in-flight native calls. close() sets
    // the flag and drains callers so the context is never terminated while a
    // thread is still inside a native call.
    private final AtomicInteger refs = new AtomicInteger(0);

    TracyLock(long lockPtr) {
        this.lockPtr = lockPtr;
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

    private void exit() {
        refs.decrementAndGet();
    }

    public boolean isAvailable() {
        return lockPtr != 0L && (refs.get() & CLOSED) == 0;
    }

    public boolean beforeLock() {
        if (!enter()) {
            return false;
        }
        try {
            return TracyNatives.nativeLockBeforeLock(lockPtr);
        } finally {
            exit();
        }
    }

    public void afterLock() {
        if (enter()) {
            try {
                TracyNatives.nativeLockAfterLock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void beforeUnlock() {
        if (enter()) {
            try {
                TracyNatives.nativeLockBeforeUnlock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void afterTryLock(boolean acquired) {
        if (enter()) {
            try {
                TracyNatives.nativeLockAfterTryLock(lockPtr, acquired);
            } finally {
                exit();
            }
        }
    }

    public void setCustomName(String name) {
        if (name != null && enter()) {
            try {
                TracyNatives.nativeLockCustomName(lockPtr, name);
            } finally {
                exit();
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
                if (lockPtr != 0L) {
                    TracyNatives.nativeLockTerminate(lockPtr);
                }
                return;
            }
        }
    }
}
