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
        assertTrue(RenderDoc.enableVulkanImplicitLayer());
        assertEquals(0L, RenderDoc.devicePointerFromVkInstance(0L));
    }

    @Test
    @Order(4)
    void loadWithNonExistentPathReturnsNoOp() {
        RenderDoc rdoc = RenderDoc.load(Paths.get("non-existent-renderdoc-library-path"));
        assertFalse(rdoc.isAvailable());
    }

    @Test
    @Order(5)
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
