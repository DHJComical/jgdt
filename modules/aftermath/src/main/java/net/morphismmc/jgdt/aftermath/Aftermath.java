package net.morphismmc.jgdt.aftermath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Java 8+ clean-room bindings for the NVIDIA Nsight Aftermath SDK ({@code GFSDK_Aftermath_Lib})
 * with Java 25+ Panama FFM Multi-Release acceleration.
 *
 * <p>All crash dump callbacks execute safely inside the native C layer (writing {@code .nv-gpudmp}
 * and {@code .nvdbg} files and resolving marker IDs from a native ring buffer) to avoid JVM
 * safepoint deadlocks during GPU TDRs. When {@code GFSDK_Aftermath_Lib} is not present or the
 * current OS is unsupported, entry points return a safe no-op instance
 * ({@link #isAvailable()} == {@code false}).</p>
 */
public interface Aftermath {

    String AFTERMATH_PATH_PROPERTY = "jgdt.aftermath.path";
    String API_VERSION_PROPERTY = "jgdt.aftermath.apiVersion";
    String JGDT_AFTERMATH_PATH_ENV = "JGDT_AFTERMATH_PATH";
    String AFTERMATH_PATH_ENV = "AFTERMATH_PATH";
    String NVSDK_AFTERMATH_DIR_ENV = "NVSDK_AFTERMATH_DIR";

    static Aftermath attach() {
        if (!AftermathNatives.ensureLoaded()) {
            return NoOpAftermath.INSTANCE;
        }
        applyApiVersionOverride();
        long handle = AftermathNatives.nativeAttach();
        return handle != 0L ? new ActiveAftermath(handle) : NoOpAftermath.INSTANCE;
    }

    static Aftermath load() {
        if (!AftermathNatives.ensureLoaded()) {
            return NoOpAftermath.INSTANCE;
        }
        applyApiVersionOverride();
        long attached = AftermathNatives.nativeAttach();
        if (attached != 0L) {
            return new ActiveAftermath(attached);
        }

        String candidate = System.getProperty(AFTERMATH_PATH_PROPERTY);
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(JGDT_AFTERMATH_PATH_ENV);
        }
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(AFTERMATH_PATH_ENV);
        }
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(NVSDK_AFTERMATH_DIR_ENV);
        }
        if (candidate != null && !candidate.trim().isEmpty()) {
            long handle = AftermathNatives.nativeLoadPath(candidate.trim());
            if (handle != 0L) {
                return new ActiveAftermath(handle);
            }
        }

        long handle = AftermathNatives.nativeLoadDefault();
        return handle != 0L ? new ActiveAftermath(handle) : NoOpAftermath.INSTANCE;
    }

    static Aftermath load(Path libraryOrDir) {
        Objects.requireNonNull(libraryOrDir, "libraryOrDir");
        if (!AftermathNatives.ensureLoaded()) {
            return NoOpAftermath.INSTANCE;
        }
        applyApiVersionOverride();
        long handle =
                AftermathNatives.nativeLoadPath(libraryOrDir.toAbsolutePath().toString());
        return handle != 0L ? new ActiveAftermath(handle) : NoOpAftermath.INSTANCE;
    }

    static void applyApiVersionOverride() {
        String raw = System.getProperty(API_VERSION_PROPERTY);
        if (raw == null || raw.trim().isEmpty()) {
            return;
        }
        try {
            int version = Integer.decode(raw.trim());
            AftermathNatives.nativeSetApiVersionOverride(version);
        } catch (NumberFormatException ignored) {
        }
    }

    static Aftermath noOp() {
        return NoOpAftermath.INSTANCE;
    }

    static boolean isFfmActive() {
        return AftermathNatives.ensureLoaded() && AftermathNatives.isFfmActive();
    }

    boolean isAvailable();

    int getApiVersion();

    AftermathResult enableGpuCrashDumps(Path dumpDirectory, int watchedApis, int featureFlags);

    default AftermathResult enableGpuCrashDumps(Path dumpDirectory) {
        return enableGpuCrashDumps(
                dumpDirectory,
                AftermathFlags.WATCHED_API_DX | AftermathFlags.WATCHED_API_VULKAN,
                AftermathFlags.CRASH_DUMP_FEATURE_DEFER_DEBUG_INFO_CALLBACKS);
    }

    AftermathResult disableGpuCrashDumps();

    void setApplicationInfo(String name, String version);

    void setDescription(int key, String value);

    void addUserDescription(String value);

    void clearDescriptions();

    CrashDumpStatus getCrashDumpStatus();

    /**
     * Polls {@link #getCrashDumpStatus()} until a terminal state ({@link CrashDumpStatus#FINISHED}
     * or {@link CrashDumpStatus#COLLECTING_DATA_FAILED}) is reached or {@code timeoutMillis} elapses.
     * Continues polling through {@link CrashDumpStatus#NOT_STARTED} and {@link CrashDumpStatus#UNKNOWN}
     * per NVIDIA's crash-dump status polling guidance.
     */
    CrashDumpStatus waitForCrashDump(long timeoutMillis);

    int getDumpCount();

    Optional<Path> getLastDumpPath();

    /**
     * Records a UTF-8 label in the native marker ring buffer and returns a non-zero 64-bit ID
     * suitable for passing to Vulkan {@code vkCmdSetCheckpointNV} (Windows/Linux) or
     * {@link #setEventMarkerId} (Windows D3D12).
     */
    long recordMarker(String label);

    String resolveRecordedMarker(long markerId);

    /** Windows D3D12 only (returns {@link AftermathResult#NOT_AVAILABLE} on Linux). */
    AftermathResult dx12Initialize(int featureFlags, long d3d12DevicePtr);

    /** Windows D3D12 only (returns {@code 0L} on Linux). */
    long dx12CreateContextHandle(long d3d12CommandListPtr);

    /** Releases a D3D12 context handle (Windows only; returns {@link AftermathResult#NOT_AVAILABLE} on Linux). */
    AftermathResult releaseContextHandle(long contextHandle);

    /** Sets an event marker on a D3D12 context handle (Windows only; returns {@link AftermathResult#NOT_AVAILABLE} on Linux). */
    AftermathResult setEventMarker(long contextHandle, String label);

    /** Sets a zero-sized marker ID on a D3D12 context handle (Windows only; returns {@link AftermathResult#NOT_AVAILABLE} on Linux). */
    AftermathResult setEventMarkerId(long contextHandle, long markerId);

    /** Windows D3D12 only (returns {@code 0L} on Linux). */
    long dx12RegisterResource(long d3d12ResourcePtr);

    /** Windows D3D12 only (returns {@link AftermathResult#NOT_AVAILABLE} on Linux). */
    AftermathResult dx12UnregisterResource(long resourceHandle);

    Optional<String> decodeToJson(byte[] dumpBytes, int decoderFlags, int formatterFlags);

    default Optional<String> decodeToJson(byte[] dumpBytes) {
        return decodeToJson(dumpBytes, AftermathFlags.DECODER_ALL_INFO, AftermathFlags.FORMATTER_UTF8_OUTPUT);
    }

    default Optional<String> decodeFileToJson(Path dumpFile, int decoderFlags, int formatterFlags) throws IOException {
        Objects.requireNonNull(dumpFile, "dumpFile");
        if (!isAvailable() || !Files.isRegularFile(dumpFile)) {
            return Optional.empty();
        }
        return decodeToJson(Files.readAllBytes(dumpFile), decoderFlags, formatterFlags);
    }

    default Optional<String> decodeFileToJson(Path dumpFile) throws IOException {
        return decodeFileToJson(dumpFile, AftermathFlags.DECODER_ALL_INFO, AftermathFlags.FORMATTER_UTF8_OUTPUT);
    }
}
