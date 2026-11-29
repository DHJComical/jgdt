package net.morphismmc.jgdt.signpost;

import java.util.concurrent.atomic.AtomicLong;

final class ActiveSignpost implements Signpost {

    private final AtomicLong handle;
    private final boolean owned;
    private final AtomicLong frameCounter = new AtomicLong(0L);

    ActiveSignpost(long handle, boolean owned) {
        this.handle = new AtomicLong(handle);
        this.owned = owned;
    }

    @Override
    public boolean isAvailable() {
        return handle.get() != 0L && SignpostNatives.nativeIsAvailable();
    }

    @Override
    public boolean isEnabled() {
        long h = handle.get();
        return h != 0L && SignpostNatives.nativeIsEnabled(h);
    }

    @Override
    public long generateId() {
        long h = handle.get();
        return h != 0L ? SignpostNatives.nativeGenerateId(h) : INVALID_ID;
    }

    @Override
    public long makeId(long pointer) {
        long h = handle.get();
        return h != 0L ? SignpostNatives.nativeMakeIdWithPointer(h, pointer) : INVALID_ID;
    }

    @Override
    public void beginInterval(long id, String message) {
        long h = handle.get();
        if (h != 0L && id != INVALID_ID) {
            SignpostNatives.nativeBeginInterval(h, id, KIND_ZONE, message);
        }
    }

    @Override
    public void endInterval(long id, String message) {
        long h = handle.get();
        if (h != 0L && id != INVALID_ID) {
            SignpostNatives.nativeEndInterval(h, id, KIND_ZONE, message);
        }
    }

    @Override
    public SignpostIntervalScope interval(String message) {
        long h = handle.get();
        if (h == 0L || message == null || !SignpostNatives.nativeIsEnabled(h)) {
            return SignpostIntervalScope.NO_OP;
        }
        long id = SignpostNatives.nativeGenerateId(h);
        if (id == INVALID_ID) {
            return SignpostIntervalScope.NO_OP;
        }
        SignpostNatives.nativeBeginInterval(h, id, KIND_ZONE, message);
        return new SignpostIntervalScope(this, id, message);
    }

    @Override
    public void emitEvent(long id, String message) {
        long h = handle.get();
        if (h != 0L && id != INVALID_ID) {
            SignpostNatives.nativeEmitEvent(h, id, KIND_MARK, message);
        }
    }

    @Override
    public void frameMark() {
        long index = frameCounter.incrementAndGet();
        long h = handle.get();
        if (h != 0L) {
            SignpostNatives.nativeEmitFrame(h, index);
        }
    }

    @Override
    public void plot(String name, double value) {
        long h = handle.get();
        if (h != 0L && name != null) {
            SignpostNatives.nativeEmitPlotDouble(h, name, value);
        }
    }

    @Override
    public void plot(String name, long value) {
        long h = handle.get();
        if (h != 0L && name != null) {
            SignpostNatives.nativeEmitPlotLong(h, name, value);
        }
    }

    @Override
    public void close() {
        if (!owned) {
            return;
        }
        long h = handle.getAndSet(0L);
        if (h != 0L) {
            SignpostNatives.nativeReleaseLog(h);
        }
    }
}
