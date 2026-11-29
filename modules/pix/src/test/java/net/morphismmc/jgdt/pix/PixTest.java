package net.morphismmc.jgdt.pix;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Paths;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class PixTest {

    @Test
    void nativeLibraryLoadsOnWindowsAndNoOpDegradesSafely() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            assertTrue(PixNatives.ensureLoaded(), "jgdt_pix.dll should load cleanly on Windows");
            String spec = System.getProperty("java.specification.version", "8");
            int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
            if (javaFeature >= 25) {
                assertTrue(Pix.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
            }
        } else {
            assertFalse(PixNatives.ensureLoaded());
        }

        Pix attached = Pix.attach();
        assertFalse(attached.isAvailable());

        Pix missing = Pix.load(Paths.get("missing-winpix-runtime.dll"));
        assertFalse(missing.isAvailable());

        Pix noOp = Pix.noOp();
        assertSame(NoOpPix.INSTANCE, noOp);
        assertFalse(noOp.isAvailable());
        assertEquals(0xFFFF1020L, Pix.rgb(0xFF, 0x10, 0x20));
        assertEquals(0x80112233L, Pix.argb(0x80, 0x11, 0x22, 0x33));
        // Index colors carry a tag bit (bit 32) so the native layer routes
        // them into the event metadata nibble instead of a color QWORD.
        assertEquals(Pix.COLOR_INDEX_TAG | 3L, Pix.colorIndex(3));
        assertEquals(Pix.COLOR_INDEX_TAG, Pix.colorIndex(8));

        try (PixEventScope scope = noOp.event("NoOpEvent")) {
            assertFalse(scope.isActive());
            noOp.setMarker("NoOpMarker");
            noOp.reportCounter("DrawCalls", 12.0f);
        }
        try (PixEventScope nullScope = noOp.event(Pix.rgb(255, 0, 0), null)) {
            assertFalse(nullScope.isActive());
        }
        try (PixEventScope nullActiveScope = new ActivePix(1L).event(Pix.rgb(255, 0, 0), null)) {
            assertFalse(nullActiveScope.isActive());
        }
        assertEquals(0, noOp.getCaptureState());
        assertEquals(-1, noOp.beginCapture(Pix.CAPTURE_TIMING, "test.wpix"));
        assertEquals(-1, noOp.endCapture(false));
        assertEquals(-1, noOp.gpuCaptureNextFrames("test.wpix", 1));
        assertEquals(-1, noOp.setTargetWindow(0L));
    }
}
