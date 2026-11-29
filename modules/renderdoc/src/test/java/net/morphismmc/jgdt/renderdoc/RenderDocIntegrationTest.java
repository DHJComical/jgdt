package net.morphismmc.jgdt.renderdoc;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import org.junit.jupiter.api.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RenderDocIntegrationTest {

    private static boolean isRenderDocInstalledLocally() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            Path defaultDll = Paths.get("C:\\Program Files\\RenderDoc\\renderdoc.dll");
            return Files.isRegularFile(defaultDll);
        }
        return Files.isRegularFile(Paths.get("/usr/lib/librenderdoc.so"))
                || Files.isRegularFile(Paths.get("/usr/lib64/librenderdoc.so"))
                || Files.isRegularFile(Paths.get("/usr/local/lib/librenderdoc.so"));
    }

    @Test
    @Order(1)
    void nativeLibraryLoadsCleanly() {
        Assumptions.assumeTrue(
                !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"),
                "No bundled macOS native for jgdt_renderdoc");
        assertTrue(RenderDocNatives.ensureLoaded(), new java.util.function.Supplier<String>() {
            @Override
            public String get() {
                Throwable err = NativeLoader.getLoadError(RenderDocNatives.LIBRARY_NAME);
                return "Failed to load bundled jgdt_renderdoc native library: " + err;
            }
        });
        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        if (javaFeature >= 25) {
            assertTrue(RenderDoc.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
        }
        String os = NativeLoader.detectOs();
        String arch = NativeLoader.detectArch();
        String resPath =
                NativeLoader.resourcePath(os, arch, NativeLoader.mapLibraryFileName(RenderDocNatives.LIBRARY_NAME, os));
        assertNotNull(
                NativeLoader.class.getResource(resPath + ".sha256"),
                "Bundled native library should ship a .sha256 sidecar at " + resPath + ".sha256");
    }

    @Test
    @Order(2)
    void attachReturnsNoOpWhenNotInjected() {
        RenderDoc rdoc = RenderDoc.attach();
        assertFalse(rdoc.isAvailable());
        assertEquals(ApiVersion.NONE, rdoc.getApiVersion());
    }

    @Test
    @Order(3)
    void enableVulkanImplicitLayerSetsEnv() {
        Assumptions.assumeTrue(
                RenderDocNatives.ensureLoaded(),
                "No bundled jgdt_renderdoc native for this platform (macOS is not packaged)");
        assertTrue(RenderDoc.enableVulkanImplicitLayer());
        assertEquals(0L, RenderDoc.devicePointerFromVkInstance(0L));
    }

    @Test
    @Order(4)
    void activeRenderDocValidatesNullAnnotationArgsWithoutThrowing() {
        ActiveRenderDoc active = new ActiveRenderDoc(1L);
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setObjectAnnotation(0L, 0L, null, "val"));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setObjectAnnotation(0L, 0L, "key", (String) null));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setObjectAnnotation(0L, 0L, null, true));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.clearObjectAnnotation(0L, 0L, null));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setGLObjectAnnotation(0L, 0, 0, null, "val"));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.clearGLObjectAnnotation(0L, 0, 0, null));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, null, "val"));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, "key", (String) null));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, "k", new float[0]));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, "k", new float[5]));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, "k", new int[0]));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.setCommandAnnotation(0L, 0L, "k", new int[5]));
        assertEquals(AnnotationResult.INVALID_ARGUMENT, active.clearCommandAnnotation(0L, 0L, null));

        Assumptions.assumeTrue(
                RenderDocNatives.ensureLoaded(),
                "No bundled jgdt_renderdoc native for this platform (macOS is not packaged)");
        assertEquals(3, RenderDocNatives.nativeSetObjectAnnotationString(0L, 0L, 0L, null, "val"));
        assertEquals(3, RenderDocNatives.nativeSetObjectAnnotationString(0L, 0L, 0L, "key", null));
        assertEquals(3, RenderDocNatives.nativeSetObjectAnnotationScalar(0L, 0L, 0L, null, 1, 1L, 0.0));
        assertEquals(3, RenderDocNatives.nativeSetGLObjectAnnotationString(0L, 0L, 0, 0, null, "val"));
        assertEquals(3, RenderDocNatives.nativeClearGLObjectAnnotation(0L, 0L, 0, 0, null));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationString(0L, 0L, 0L, null, "val"));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationScalar(0L, 0L, 0L, null, 1, 1L, 0.0));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationFloatVec(0L, 0L, 0L, "k", null));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationFloatVec(0L, 0L, 0L, "k", new float[0]));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationFloatVec(0L, 0L, 0L, "k", new float[5]));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationIntVec(0L, 0L, 0L, "k", null));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationIntVec(0L, 0L, 0L, "k", new int[0]));
        assertEquals(3, RenderDocNatives.nativeSetCommandAnnotationIntVec(0L, 0L, 0L, "k", new int[5]));

        long[] ts = new long[] {99L};
        assertNull(RenderDocNatives.nativeGetCapture(1L, -1, ts));
        assertEquals(0L, ts[0]);

        int[] ver = new int[] {7, 8, 9};
        RenderDocNatives.nativeGetApiVersion(0L, ver);
        assertArrayEquals(new int[] {0, 0, 0}, ver);
    }

    @Test
    @Order(5)
    void loadWithNonExistentPathReturnsNoOp() {
        RenderDoc rdoc = RenderDoc.load(Paths.get("non-existent-renderdoc-library-path"));
        assertFalse(rdoc.isAvailable());
    }

    @Test
    @Order(6)
    void loadFindsInstalledRenderDocWhenPresent() {
        Assumptions.assumeTrue(isRenderDocInstalledLocally(), "RenderDoc is not installed locally on this machine");

        RenderDoc rdoc = RenderDoc.load();
        assertTrue(rdoc.isAvailable(), "RenderDoc.load() should succeed when RenderDoc is installed");
        assertTrue(rdoc.getApiVersion().isAtLeast(1, 6, 0), "Expected API >= 1.6.0, got " + rdoc.getApiVersion());

        String previousTemplate = rdoc.getCaptureFilePathTemplate();
        try {
            String testTemplate = "build/test-captures/jgdt_unit_test";
            rdoc.setCaptureFilePathTemplate(testTemplate);
            assertTrue(rdoc.getCaptureFilePathTemplate().contains("jgdt_unit_test"));

            int originalOverlay = rdoc.getOverlayBits();
            rdoc.maskOverlayBits(OverlayBits.NONE, OverlayBits.ENABLED | OverlayBits.FRAME_NUMBER);
            assertEquals(OverlayBits.ENABLED | OverlayBits.FRAME_NUMBER, rdoc.getOverlayBits());
            rdoc.maskOverlayBits(OverlayBits.NONE, originalOverlay);

            assertTrue(rdoc.setCaptureOptionU32(CaptureOption.ALLOW_VSYNC, 1));
            assertEquals(1, rdoc.getCaptureOptionU32(CaptureOption.ALLOW_VSYNC));

            RenderDoc reattached = RenderDoc.attach();
            assertTrue(reattached.isAvailable());
            assertEquals(rdoc.getApiVersion(), reattached.getApiVersion());

            if (rdoc.getApiVersion().isAtLeast(1, 7, 0)) {
                AnnotationResult objRes = rdoc.setObjectAnnotation(0L, 0L, "jgdt.test.key", "val");
                assertTrue(
                        objRes != AnnotationResult.SUCCESS,
                        "Expected non-success for null device/object, got " + objRes);
                AnnotationResult cmdRes = rdoc.setCommandAnnotation(0L, 0L, "jgdt.test.vec", 1.0f, 2.0f, 3.0f);
                assertTrue(
                        cmdRes != AnnotationResult.SUCCESS,
                        "Expected non-success for null device/queue, got " + cmdRes);
            }
        } finally {
            if (previousTemplate != null && !previousTemplate.isEmpty()) {
                rdoc.setCaptureFilePathTemplate(previousTemplate);
            }
        }
    }
}
