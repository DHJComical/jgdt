package net.morphismmc.jgdt.nvtx;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

final class ActiveNvtxDomain implements NvtxDomain {

    private final String name;
    private final long handle;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    ActiveNvtxDomain(String name, long handle) {
        this.name = Objects.requireNonNull(name, "name");
        this.handle = handle;
    }

    @Override
    public boolean isAvailable() {
        return !closed.get() && handle != 0L;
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
        if (closed.get()) {
            return -1;
        }
        return NvtxNatives.nativeDomainRangePush(handle, message, argbColor, category);
    }

    @Override
    public int pushRange(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (closed.get() || messageHandle == null || !messageHandle.isValid()) {
            return -1;
        }
        return NvtxNatives.nativeDomainRangePushRegistered(handle, messageHandle.nativeHandle(), argbColor, category);
    }

    @Override
    public int popRange() {
        if (closed.get()) {
            return -1;
        }
        return NvtxNatives.nativeDomainRangePop(handle);
    }

    @Override
    public NvtxRange range(String message, int argbColor, int category) {
        if (closed.get()) {
            return NvtxRange.NO_OP;
        }
        NvtxNatives.nativeDomainRangePush(handle, message, argbColor, category);
        return new NvtxRange(handle, true);
    }

    @Override
    public NvtxRange range(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (closed.get() || messageHandle == null || !messageHandle.isValid()) {
            return NvtxRange.NO_OP;
        }
        NvtxNatives.nativeDomainRangePushRegistered(handle, messageHandle.nativeHandle(), argbColor, category);
        return new NvtxRange(handle, true);
    }

    @Override
    public long startRange(String message) {
        return startRange(message, NvtxColors.NONE, 0);
    }

    @Override
    public long startRange(String message, int argbColor, int category) {
        if (closed.get()) {
            return 0L;
        }
        return NvtxNatives.nativeDomainRangeStart(handle, message, argbColor, category);
    }

    @Override
    public void endRange(long rangeId) {
        if (!closed.get() && rangeId != 0L) {
            NvtxNatives.nativeDomainRangeEnd(handle, rangeId);
        }
    }

    @Override
    public void mark(String message, int argbColor, int category) {
        if (!closed.get()) {
            NvtxNatives.nativeDomainMark(handle, message, argbColor, category);
        }
    }

    @Override
    public void mark(NvtxStringHandle messageHandle, int argbColor, int category) {
        if (!closed.get() && messageHandle != null && messageHandle.isValid()) {
            NvtxNatives.nativeDomainMarkRegistered(handle, messageHandle.nativeHandle(), argbColor, category);
        }
    }

    @Override
    public NvtxStringHandle registerString(String value) {
        if (closed.get() || value == null) {
            return new NvtxStringHandle(0L);
        }
        return new NvtxStringHandle(NvtxNatives.nativeDomainRegisterString(handle, value));
    }

    @Override
    public void nameCategory(int category, String categoryName) {
        if (!closed.get() && categoryName != null) {
            NvtxNatives.nativeDomainNameCategory(handle, category, categoryName);
        }
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            NvtxNatives.nativeDomainDestroy(handle);
        }
    }
}
