package net.morphismmc.jgdt.aftermath;

import java.nio.file.Path;
import java.util.Optional;

final class NoOpAftermath implements Aftermath {

    static final NoOpAftermath INSTANCE = new NoOpAftermath();

    private NoOpAftermath() {}

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public int getApiVersion() {
        return 0;
    }

    @Override
    public AftermathResult enableGpuCrashDumps(Path dumpDirectory, int watchedApis, int featureFlags) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public AftermathResult disableGpuCrashDumps() {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public void setApplicationInfo(String name, String version) {}

    @Override
    public void setDescription(int key, String value) {}

    @Override
    public void addUserDescription(String value) {}

    @Override
    public void clearDescriptions() {}

    @Override
    public CrashDumpStatus getCrashDumpStatus() {
        return CrashDumpStatus.UNKNOWN;
    }

    @Override
    public CrashDumpStatus waitForCrashDump(long timeoutMillis) {
        return CrashDumpStatus.UNKNOWN;
    }

    @Override
    public int getDumpCount() {
        return 0;
    }

    @Override
    public Optional<Path> getLastDumpPath() {
        return Optional.empty();
    }

    @Override
    public long recordMarker(String label) {
        return 0L;
    }

    @Override
    public String resolveRecordedMarker(long markerId) {
        return null;
    }

    @Override
    public AftermathResult dx12Initialize(int featureFlags, long d3d12DevicePtr) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public long dx12CreateContextHandle(long d3d12CommandListPtr) {
        return 0L;
    }

    @Override
    public AftermathResult releaseContextHandle(long contextHandle) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public AftermathResult setEventMarker(long contextHandle, String label) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public AftermathResult setEventMarkerId(long contextHandle, long markerId) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public long dx12RegisterResource(long d3d12ResourcePtr) {
        return 0L;
    }

    @Override
    public AftermathResult dx12UnregisterResource(long resourceHandle) {
        return AftermathResult.NOT_AVAILABLE;
    }

    @Override
    public Optional<String> decodeToJson(byte[] dumpBytes, int decoderFlags, int formatterFlags) {
        return Optional.empty();
    }
}
