package net.morphismmc.jgdt.tracy;

import java.util.Objects;

/**
 * Tracy GPU timeline context wrapper for custom OpenGL/Vulkan/Direct3D/Metal GPU timestamp integration.
 */
public final class TracyGpuContext {

    private final byte contextId;
    private final boolean available;

    TracyGpuContext(byte contextId, boolean available) {
        this.contextId = contextId;
        this.available = available;
    }

    public byte getContextId() {
        return contextId;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setName(String name) {
        if (available && name != null) {
            TracyNatives.nativeGpuContextName(contextId, name);
        }
    }

    public void zoneBegin(SourceLocation location, short queryId) {
        Objects.requireNonNull(location, "location");
        if (available && location.isValid()) {
            TracyNatives.nativeGpuZoneBegin(location.nativePointer(), queryId, contextId);
        }
    }

    public void zoneEnd(short queryId) {
        if (available) {
            TracyNatives.nativeGpuZoneEnd(queryId, contextId);
        }
    }

    public void emitGpuTime(short queryId, long gpuTime) {
        if (available) {
            TracyNatives.nativeGpuTime(gpuTime, queryId, contextId);
        }
    }

    public void calibrate(long gpuTime, long cpuDelta) {
        if (available) {
            TracyNatives.nativeGpuCalibration(gpuTime, cpuDelta, contextId);
        }
    }

    public void timeSync(long gpuTime) {
        if (available) {
            TracyNatives.nativeGpuTimeSync(gpuTime, contextId);
        }
    }
}
