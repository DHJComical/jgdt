package net.morphismmc.jgdt.renderdoc;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NoOpRenderDocTest {

    @Test
    void allMethodsDegradeSafelyWithoutThrowing() {
        RenderDoc rdoc = RenderDoc.noOp();
        assertSame(NoOpRenderDoc.INSTANCE, rdoc);
        assertFalse(rdoc.isAvailable());
        assertEquals(ApiVersion.NONE, rdoc.getApiVersion());
        assertFalse(rdoc.getApiVersion().isAtLeast(1, 0, 0));

        assertFalse(rdoc.setCaptureOptionU32(CaptureOption.API_VALIDATION, 1));
        assertFalse(rdoc.setCaptureOptionF32(CaptureOption.DELAY_FOR_DEBUGGER, 1.0f));
        assertEquals(-1, rdoc.getCaptureOptionU32(CaptureOption.ALLOW_VSYNC));
        assertEquals(-Float.MAX_VALUE, rdoc.getCaptureOptionF32(CaptureOption.DELAY_FOR_DEBUGGER));

        rdoc.setFocusToggleKeys(InputButton.F11);
        rdoc.setCaptureKeys(InputButton.F12, InputButton.PRINT_SCREEN);
        assertEquals(OverlayBits.NONE, rdoc.getOverlayBits());
        rdoc.maskOverlayBits(OverlayBits.ALL, OverlayBits.DEFAULT);
        rdoc.removeHooks();
        rdoc.unloadCrashHandler();

        rdoc.setCaptureFilePathTemplate("captures/test");
        assertEquals("", rdoc.getCaptureFilePathTemplate());
        assertEquals(0, rdoc.getNumCaptures());
        assertFalse(rdoc.getCapture(0).isPresent());
        rdoc.setCaptureFileComments(null, "comment");

        assertFalse(rdoc.isTargetControlConnected());
        assertEquals(0, rdoc.launchReplayUI(false));
        assertEquals(0, rdoc.launchReplayUI(true, "capture.rdc"));
        assertFalse(rdoc.showReplayUI());

        rdoc.setActiveWindow(0L, 0L);
        rdoc.triggerCapture();
        rdoc.triggerMultiFrameCapture(2);
        rdoc.startFrameCapture();
        assertFalse(rdoc.isFrameCapturing());
        assertFalse(rdoc.endFrameCapture());
        assertFalse(rdoc.discardFrameCapture());
        rdoc.setCaptureTitle("NoOp Title");

        CaptureScope scope = rdoc.captureFrame();
        scope.setTitle("Scoped");
        scope.close();
        assertTrue(scope.isClosed());
        assertFalse(scope.isSucceeded());
        assertFalse(scope.isDiscarded());

        CaptureScope discardedScope = rdoc.captureFrame(123L, 456L);
        // Discard unsupported on NoOp: the scope must stay open so close()
        // ends the capture rather than leaving RenderDoc stuck mid-capture.
        assertFalse(discardedScope.discard());
        assertFalse(discardedScope.isClosed());
        assertFalse(discardedScope.isDiscarded());
        discardedScope.close();
        assertTrue(discardedScope.isClosed());
        assertFalse(discardedScope.isDiscarded());
        assertFalse(discardedScope.isSucceeded());

        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", "v"));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", true));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", 1));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", 1L));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", 1.0f));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setObjectAnnotation(0L, 1L, "k", 1.0));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.clearObjectAnnotation(0L, 1L, "k"));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setGLObjectAnnotation(0L, 0x1702, 1, "k", "v"));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.clearGLObjectAnnotation(0L, 0x1702, 1, "k"));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", "v"));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", false));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1L));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1.0f));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1.0));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1.0f, 2.0f));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.setCommandAnnotation(0L, 1L, "k", 1, 2));
        assertEquals(AnnotationResult.UNSUPPORTED, rdoc.clearCommandAnnotation(0L, 1L, "k"));
    }
}
