package net.morphismmc.jgdt.aftermath;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

final class ActiveAftermath implements Aftermath {

    private final long handle;
    private final AtomicInteger nextUserDescOffset = new AtomicInteger(0);

    ActiveAftermath(long handle) {
        this.handle = handle;
    }

    @Override
    public boolean isAvailable() {
        return handle != 0L;
    }

    @Override
    public int getApiVersion() {
        return AftermathNatives.nativeGetNegotiatedApiVersion(handle);
    }

    @Override
    public AftermathResult enableGpuCrashDumps(Path dumpDirectory, int watchedApis, int featureFlags) {
        String dirStr = dumpDirectory != null ? dumpDirectory.toAbsolutePath().toString() : null;
        return AftermathResult.of(
                AftermathNatives.nativeEnableGpuCrashDumps(handle, dirStr, watchedApis, featureFlags));
    }

    @Override
    public AftermathResult disableGpuCrashDumps() {
        return AftermathResult.of(AftermathNatives.nativeDisableGpuCrashDumps(handle));
    }

    @Override
    public void setApplicationInfo(String name, String version) {
        if (name != null) {
            AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_APPLICATION_NAME, name);
        }
        if (version != null) {
            AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_APPLICATION_VERSION, version);
        }
    }

    @Override
    public void setDescription(int key, String value) {
        AftermathNatives.nativeSetDescription(key, value);
    }

    @Override
    public void addUserDescription(String value) {
        if (value == null) {
            return;
        }
        int offset = nextUserDescOffset.getAndIncrement();
        AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_USER_DEFINED + offset, value);
    }

    @Override
    public void clearDescriptions() {
        nextUserDescOffset.set(0);
        AftermathNatives.nativeClearDescriptions();
    }

    @Override
    public CrashDumpStatus getCrashDumpStatus() {
        return CrashDumpStatus.fromCode(AftermathNatives.nativeGetCrashDumpStatus(handle));
    }

    @Override
    public CrashDumpStatus waitForCrashDump(long timeoutMillis) {
        long deadlineNanos = System.nanoTime() + Math.max(0L, timeoutMillis) * 1_000_000L;
        CrashDumpStatus status = getCrashDumpStatus();
        while (!status.isTerminal() && System.nanoTime() < deadlineNanos) {
            try {
                Thread.sleep(10L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            status = getCrashDumpStatus();
        }
        return status;
    }

    @Override
    public int getDumpCount() {
        return AftermathNatives.nativeGetDumpCount();
    }

    @Override
    public Optional<Path> getLastDumpPath() {
        String path = AftermathNatives.nativeGetLastDumpPath();
        return path != null && !path.isEmpty() ? Optional.of(Paths.get(path)) : Optional.empty();
    }

    @Override
    public long recordMarker(String label) {
        return label != null ? AftermathNatives.nativeRecordMarker(label) : 0L;
    }

    @Override
    public String resolveRecordedMarker(long markerId) {
        return markerId != 0L ? AftermathNatives.nativeResolveRecordedMarker(markerId) : null;
    }

    @Override
    public AftermathResult dx12Initialize(int featureFlags, long d3d12DevicePtr) {
        return AftermathResult.of(AftermathNatives.nativeDx12Initialize(handle, featureFlags, d3d12DevicePtr));
    }

    @Override
    public long dx12CreateContextHandle(long d3d12CommandListPtr) {
        return AftermathNatives.nativeDx12CreateContextHandle(handle, d3d12CommandListPtr);
    }

    @Override
    public AftermathResult releaseContextHandle(long contextHandle) {
        return AftermathResult.of(AftermathNatives.nativeReleaseContextHandle(handle, contextHandle));
    }

    @Override
    public AftermathResult setEventMarker(long contextHandle, String label) {
        return AftermathResult.of(AftermathNatives.nativeSetEventMarker(handle, contextHandle, label));
    }

    @Override
    public AftermathResult setEventMarkerId(long contextHandle, long markerId) {
        return AftermathResult.of(AftermathNatives.nativeSetEventMarkerId(handle, contextHandle, markerId));
    }

    @Override
    public long dx12RegisterResource(long d3d12ResourcePtr) {
        return AftermathNatives.nativeDx12RegisterResource(handle, d3d12ResourcePtr);
    }

    @Override
    public AftermathResult dx12UnregisterResource(long resourceHandle) {
        return AftermathResult.of(AftermathNatives.nativeDx12UnregisterResource(handle, resourceHandle));
    }

    @Override
    public Optional<String> decodeToJson(byte[] dumpBytes, int decoderFlags, int formatterFlags) {
        if (dumpBytes == null || dumpBytes.length == 0) {
            return Optional.empty();
        }
        String json = AftermathNatives.nativeDecodeToJson(handle, dumpBytes, decoderFlags, formatterFlags);
        return json != null ? Optional.of(json) : Optional.empty();
    }
}
