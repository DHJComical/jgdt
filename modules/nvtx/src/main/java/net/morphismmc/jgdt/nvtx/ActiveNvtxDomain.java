package net.morphismmc.jgdt.nvtx;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

final class ActiveNvtxDomain implements NvtxDomain {

    private static final int CLOSED = 1 << 30;

    private final String name;
    private final long handle;
    // High bit = closed; low bits = in-flight native calls. close() sets the
    // flag and drains callers so the domain is never destroyed underneath a
    // thread that is still inside a native call.
    private final AtomicInteger refs = new AtomicInteger(0);

    ActiveNvtxDomain(String name, long handle) {
        this.name = Objects.requireNonNull(name, "name");
        this.handle = handle;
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

    @Override
    public boolean isAvailable() {
        return (refs.get() & CLOSED) == 0 && handle != 0L;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int pushRange(String message) {
        return pushRange(message, NvtxColors.NONE, 0);
    }

    @Override
    public int pushRange(String message, int argbColor) {
        return pushRange(message, argbColor, 0);
    }

    @Override
    public int pushRange(String message, int argbColor, int category) {
        if (!enter()) {
            return -1;
        }
        try {
            return NvtxNatives.nativeDomainRangePush(handle, message, argbColor, category);
        } finally {
            exit();
        }
    }

    @Override
    public int pushRange(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (messageHandle == null || !messageHandle.isValid() || !enter()) {
            return -1;
        }
        try {
            return NvtxNatives.nativeDomainRangePushRegistered(
                    handle, messageHandle.nativeHandle(), argbColor, category);
        } finally {
            exit();
        }
    }

    @Override
    public int popRange() {
        if (!enter()) {
            return -1;
        }
        try {
            return NvtxNatives.nativeDomainRangePop(handle);
        } finally {
            exit();
        }
    }

    @Override
    public NvtxRange range(String message, int argbColor, int category) {
        if (!enter()) {
            return NvtxRange.NO_OP;
        }
        try {
            int rc = NvtxNatives.nativeDomainRangePush(handle, message, argbColor, category);
            return rc < 0 ? NvtxRange.NO_OP : new NvtxRange(this, true);
        } finally {
            exit();
        }
    }

    @Override
    public NvtxRange range(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (messageHandle == null || !messageHandle.isValid() || !enter()) {
            return NvtxRange.NO_OP;
        }
        try {
            int rc = NvtxNatives.nativeDomainRangePushRegistered(
                    handle, messageHandle.nativeHandle(), argbColor, category);
            return rc < 0 ? NvtxRange.NO_OP : new NvtxRange(this, true);
        } finally {
            exit();
        }
    }

    @Override
    public long startRange(String message) {
        return startRange(message, NvtxColors.NONE, 0);
    }

    @Override
    public long startRange(String message, int argbColor, int category) {
        if (!enter()) {
            return 0L;
        }
        try {
            return NvtxNatives.nativeDomainRangeStart(handle, message, argbColor, category);
        } finally {
            exit();
        }
    }

    @Override
    public void endRange(long rangeId) {
        if (rangeId != 0L && enter()) {
            try {
                NvtxNatives.nativeDomainRangeEnd(handle, rangeId);
            } finally {
                exit();
            }
        }
    }

    @Override
    public void mark(String message, int argbColor, int category) {
        if (enter()) {
            try {
                NvtxNatives.nativeDomainMark(handle, message, argbColor, category);
            } finally {
                exit();
            }
        }
    }

    @Override
    public void mark(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (messageHandle != null && messageHandle.isValid() && enter()) {
            try {
                NvtxNatives.nativeDomainMarkRegistered(handle, messageHandle.nativeHandle(), argbColor, category);
            } finally {
                exit();
            }
        }
    }

    @Override
    public NvtxStringHandle registerString(String value) {
        if (value == null || !enter()) {
            return new NvtxStringHandle(0L);
        }
        try {
            return new NvtxStringHandle(NvtxNatives.nativeDomainRegisterString(handle, value));
        } finally {
            exit();
        }
    }

    @Override
    public void nameCategory(int category, String categoryName) {
        if (categoryName != null && enter()) {
            try {
                NvtxNatives.nativeDomainNameCategory(handle, category, categoryName);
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
                if (handle != 0L) {
                    NvtxNatives.nativeDomainDestroy(handle);
                }
                return;
            }
        }
    }
}
