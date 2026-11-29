package net.morphismmc.jgdt.aftermath;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AftermathTest {

    @Test
    @Order(1)
    void nativeLibraryLoadsOnWindowsAndLinuxWithFfmOnJava25Plus() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        boolean isMac = os.contains("mac") || os.contains("darwin");
        if (!isMac) {
            assertTrue(AftermathNatives.ensureLoaded(), "jgdt_aftermath should load cleanly on Windows/Linux");
            String spec = System.getProperty("java.specification.version", "8");
            int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
            if (javaFeature >= 25) {
                assertTrue(Aftermath.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
            }
            String detOs = NativeLoader.detectOs();
            String detArch = NativeLoader.detectArch();
            String resPath = NativeLoader.resourcePath(
                    detOs, detArch, NativeLoader.mapLibraryFileName(AftermathNatives.LIBRARY_NAME, detOs));
            assertNotNull(NativeLoader.class.getResource(resPath + ".sha256"));
        } else {
            assertFalse(AftermathNatives.ensureLoaded());
        }
    }

    @Test
    @Order(2)
    void noOpAndMissingLibraryDegradeCleanly() throws Exception {
        Aftermath noop = Aftermath.noOp();
        assertSame(NoOpAftermath.INSTANCE, noop);
        assertFalse(noop.isAvailable());
        assertEquals(0, noop.getApiVersion());
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.enableGpuCrashDumps(Paths.get("build/dumps")));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.disableGpuCrashDumps());
        assertEquals(CrashDumpStatus.UNKNOWN, noop.getCrashDumpStatus());
        assertEquals(CrashDumpStatus.UNKNOWN, noop.waitForCrashDump(10L));
        assertEquals(0, noop.getDumpCount());
        assertFalse(noop.getLastDumpPath().isPresent());
        assertEquals(0L, noop.recordMarker("TestMarker"));
        assertNull(noop.resolveRecordedMarker(1L));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.dx12Initialize(AftermathFlags.DX12_FEATURE_MINIMUM, 1L));
        assertEquals(0L, noop.dx12CreateContextHandle(1L));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.releaseContextHandle(1L));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.setEventMarker(1L, "Draw"));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.setEventMarkerId(1L, 1L));
        assertEquals(0L, noop.dx12RegisterResource(1L));
        assertEquals(AftermathResult.NOT_AVAILABLE, noop.dx12UnregisterResource(1L));
        assertFalse(noop.decodeToJson(new byte[] {1, 2, 3}).isPresent());
        assertFalse(noop.decodeFileToJson(Paths.get("missing.nv-gpudmp")).isPresent());

        assertFalse(Aftermath.attach().isAvailable());
        assertFalse(Aftermath.load(Paths.get("missing-gfsdk-aftermath-lib.dll")).isAvailable());
        assertThrows(NullPointerException.class, () -> Aftermath.load(null));
    }

    @Test
    @Order(3)
    void nativeMarkerRingBufferAndDescriptionsWorkWhenNativeLoaded() {
        if (!AftermathNatives.ensureLoaded()) {
            return;
        }
        long id1 = AftermathNatives.nativeRecordMarker("ShadowPass/Directional");
        long id2 = AftermathNatives.nativeRecordMarker("GBuffer/Opaque");
        assertTrue(id1 != 0L);
        assertTrue(id2 > id1);

        assertEquals("ShadowPass/Directional", AftermathNatives.nativeResolveRecordedMarker(id1));
        assertEquals("GBuffer/Opaque", AftermathNatives.nativeResolveRecordedMarker(id2));
        assertNull(AftermathNatives.nativeResolveRecordedMarker(0L));
        assertNull(AftermathNatives.nativeResolveRecordedMarker(999_999_999L));

        StringBuilder longLabel = new StringBuilder();
        for (int i = 0; i < 400; i++) {
            longLabel.append('x');
        }
        long longId = AftermathNatives.nativeRecordMarker(longLabel.toString());
        String resolvedLong = AftermathNatives.nativeResolveRecordedMarker(longId);
        assertNotNull(resolvedLong);
        assertEquals(255, resolvedLong.length());

        AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_APPLICATION_NAME, "jgdt-test");
        AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_USER_DEFINED, "Scene=Sponza");
        AftermathNatives.nativeSetDescription(AftermathFlags.DESC_KEY_USER_DEFINED, null);
        AftermathNatives.nativeClearDescriptions();

        assertEquals(0, AftermathNatives.nativeGetDumpCount());
        assertNull(AftermathNatives.nativeGetLastDumpPath());

        ActiveAftermath synthetic = new ActiveAftermath(0L);
        assertFalse(synthetic.isAvailable());
        assertFalse(synthetic.decodeToJson(null).isPresent());
        assertFalse(synthetic.decodeToJson(new byte[0]).isPresent());
        assertEquals(0L, synthetic.recordMarker(null));
        assertNull(synthetic.resolveRecordedMarker(0L));
    }

    @Test
    @Order(4)
    void resultAndStatusValueTypesWorkAsExpected() {
        assertTrue(AftermathResult.SUCCESS.isSuccess());
        assertFalse(AftermathResult.NOT_AVAILABLE.isSuccess());
        assertEquals(AftermathResult.SUCCESS, AftermathResult.of(0x1));
        assertEquals(AftermathResult.FAIL_VERSION_MISMATCH, AftermathResult.of(0xBAD00001));
        assertEquals(AftermathResult.FAIL_INVALID_PARAMETER, AftermathResult.of(0xBAD00004));
        assertEquals(AftermathResult.FAIL_DISABLED, AftermathResult.of(0xBAD00016));
        assertEquals(AftermathResult.of(0xDEAD), AftermathResult.of(0xDEAD));
        assertEquals("SUCCESS(0x1)", AftermathResult.SUCCESS.toString());

        assertEquals(CrashDumpStatus.NOT_STARTED, CrashDumpStatus.fromCode(0));
        assertEquals(CrashDumpStatus.FINISHED, CrashDumpStatus.fromCode(4));
        assertEquals(CrashDumpStatus.UNKNOWN, CrashDumpStatus.fromCode(5));
        assertEquals(CrashDumpStatus.UNKNOWN, CrashDumpStatus.fromCode(99));
        assertTrue(CrashDumpStatus.FINISHED.isTerminal());
        assertTrue(CrashDumpStatus.COLLECTING_DATA_FAILED.isTerminal());
        assertFalse(CrashDumpStatus.COLLECTING_DATA.isTerminal());
    }

    @Test
    @Order(5)
    void liveAftermathRuntimeLoadsAndEnablesCrashDumpsWhenPresent(@TempDir Path tempDir) {
        Aftermath aftermath = Aftermath.load();
        if (!aftermath.isAvailable()) {
            return;
        }
        aftermath.setApplicationInfo("jgdt-aftermath-test", "0.1.0");
        aftermath.addUserDescription("Suite=AftermathTest");

        AftermathResult enableRes = aftermath.enableGpuCrashDumps(
                tempDir,
                AftermathFlags.WATCHED_API_VULKAN,
                AftermathFlags.CRASH_DUMP_FEATURE_DEFER_DEBUG_INFO_CALLBACKS);
        assertTrue(
                enableRes.isSuccess() || enableRes.equals(AftermathResult.FAIL_DISABLED),
                "Unexpected enableGpuCrashDumps result: " + enableRes);

        if (enableRes.isSuccess()) {
            assertTrue(aftermath.getApiVersion() >= 0x0000210, "Expected negotiated Aftermath API version");
            CrashDumpStatus status = aftermath.getCrashDumpStatus();
            assertNotEquals(CrashDumpStatus.UNKNOWN, status);
            long markerId = aftermath.recordMarker("TestBreadcrumb");
            assertEquals("TestBreadcrumb", aftermath.resolveRecordedMarker(markerId));
            AftermathResult disableRes = aftermath.disableGpuCrashDumps();
            assertTrue(disableRes.isSuccess(), "Expected disableGpuCrashDumps to succeed, got: " + disableRes);
        }
    }
}
