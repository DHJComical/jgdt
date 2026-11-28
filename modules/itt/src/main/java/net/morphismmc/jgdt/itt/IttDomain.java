package net.morphismmc.jgdt.itt;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Intel ITT domain wrapper for tasks, frames, and markers.
 */
public final class IttDomain {

    private final String name;
    private final long handle;
    private final ConcurrentHashMap<String, IttStringHandle> stringCache = new ConcurrentHashMap<>();

    IttDomain(String name, long handle) {
        this.name = Objects.requireNonNull(name, "name");
        this.handle = handle;
    }

    public boolean isAvailable() {
        return handle != 0L;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return handle != 0L && IttNatives.nativeDomainIsEnabled(handle);
    }

    public void setEnabled(boolean enabled) {
        if (handle != 0L) {
            IttNatives.nativeDomainSetEnabled(handle, enabled);
        }
    }

    public IttStringHandle stringHandle(String value) {
        Objects.requireNonNull(value, "value");
        if (handle == 0L) {
            return new IttStringHandle(0L);
        }
        IttStringHandle cached = stringCache.get(value);
        if (cached != null) {
            return cached;
        }
        return stringCache.computeIfAbsent(value, new Function<String, IttStringHandle>() {
            @Override
            public IttStringHandle apply(String s) {
                return new IttStringHandle(IttNatives.nativeStringHandleCreate(s));
            }
        });
    }

    public IttTaskScope task(String taskName) {
        return task(stringHandle(taskName));
    }

    public IttTaskScope task(IttStringHandle taskName) {
        Objects.requireNonNull(taskName, "taskName");
        if (handle == 0L || !taskName.isValid()) {
            return IttTaskScope.NO_OP;
        }
        IttNatives.nativeTaskBegin(handle, taskName.nativeHandle());
        return new IttTaskScope(handle, true);
    }

    public void beginTask(String taskName) {
        IttStringHandle sh = stringHandle(taskName);
        if (handle != 0L && sh.isValid()) {
            IttNatives.nativeTaskBegin(handle, sh.nativeHandle());
        }
    }

    public void endTask() {
        if (handle != 0L) {
            IttNatives.nativeTaskEnd(handle);
        }
    }

    public IttFrameScope frame() {
        if (handle == 0L) {
            return IttFrameScope.NO_OP;
        }
        IttNatives.nativeFrameBegin(handle);
        return new IttFrameScope(handle, true);
    }

    public void beginFrame() {
        if (handle != 0L) {
            IttNatives.nativeFrameBegin(handle);
        }
    }

    public void endFrame() {
        if (handle != 0L) {
            IttNatives.nativeFrameEnd(handle);
        }
    }

    public void marker(String markerName, IttScope scope) {
        Objects.requireNonNull(scope, "scope");
        IttStringHandle sh = stringHandle(markerName);
        if (handle != 0L && sh.isValid()) {
            IttNatives.nativeMarker(handle, sh.nativeHandle(), scope.nativeValue());
        }
    }
}
