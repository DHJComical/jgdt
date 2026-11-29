package net.morphismmc.jgdt.tracy;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracy shared (read/write) lockable context wrapper.
 */
public final class TracySharedLock implements AutoCloseable {

    private static final int CLOSED = 1 << 30;

    private final long lockPtr;
    private final AtomicInteger refs = new AtomicInteger(0);

    TracySharedLock(long lockPtr) {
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
            return TracyNatives.nativeSharedLockBeforeLock(lockPtr);
        } finally {
            exit();
        }
    }

    public void afterLock() {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockAfterLock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void beforeUnlock() {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockBeforeUnlock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void afterTryLock(boolean acquired) {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockAfterTryLock(lockPtr, acquired);
            } finally {
                exit();
            }
        }
    }

    public boolean beforeSharedLock() {
        if (!enter()) {
            return false;
        }
        try {
            return TracyNatives.nativeSharedLockBeforeSharedLock(lockPtr);
        } finally {
            exit();
        }
    }

    public void afterSharedLock() {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockAfterSharedLock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void beforeSharedUnlock() {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockBeforeSharedUnlock(lockPtr);
            } finally {
                exit();
            }
        }
    }

    public void afterTrySharedLock(boolean acquired) {
        if (enter()) {
            try {
                TracyNatives.nativeSharedLockAfterTrySharedLock(lockPtr, acquired);
            } finally {
                exit();
            }
        }
    }

    public void setCustomName(String name) {
        if (name != null && enter()) {
            try {
                TracyNatives.nativeSharedLockCustomName(lockPtr, name);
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
                    TracyNatives.nativeSharedLockTerminate(lockPtr);
                }
                return;
            }
        }
    }
}
