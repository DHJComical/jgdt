package net.morphismmc.jgdt.renderdoc;

import java.util.Optional;

final class NoOpRenderDoc implements RenderDoc {

    static final NoOpRenderDoc INSTANCE = new NoOpRenderDoc();

    private NoOpRenderDoc() {}

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public ApiVersion getApiVersion() {
        return ApiVersion.NONE;
    }

    @Override
    public boolean setCaptureOptionU32(CaptureOption option, int value) {
        return false;
    }

    @Override
    public boolean setCaptureOptionF32(CaptureOption option, float value) {
        return false;
    }

    @Override
    public int getCaptureOptionU32(CaptureOption option) {
        return -1;
    }

    @Override
    public float getCaptureOptionF32(CaptureOption option) {
        return -Float.MAX_VALUE;
    }

    @Override
    public void setFocusToggleKeys(InputButton... keys) {}

    @Override
    public void setCaptureKeys(InputButton... keys) {}

    @Override
    public int getOverlayBits() {
        return OverlayBits.NONE;
    }

    @Override
    public void maskOverlayBits(int andMask, int orMask) {}

    @Override
    public void removeHooks() {}

    @Override
    public void unloadCrashHandler() {}

    @Override
    public String getCaptureFilePathTemplate() {
        return "";
    }

    @Override
    public void setCaptureFilePathTemplate(String pathTemplate) {}

    @Override
    public int getNumCaptures() {
        return 0;
    }

    @Override
    public Optional<CaptureInfo> getCapture(int index) {
        return Optional.empty();
    }

    @Override
    public void setCaptureFileComments(String filePath, String comments) {}

    @Override
    public boolean isTargetControlConnected() {
        return false;
    }

    @Override
    public int launchReplayUI(boolean connectTargetControl, String cmdline) {
        return 0;
    }

    @Override
    public boolean showReplayUI() {
        return false;
    }

    @Override
    public void setActiveWindow(long devicePointer, long windowHandle) {}

    @Override
    public void triggerCapture() {}

    @Override
    public void triggerMultiFrameCapture(int numFrames) {}

    @Override
    public void startFrameCapture(long devicePointer, long windowHandle) {}

    @Override
    public boolean isFrameCapturing() {
        return false;
    }

    @Override
    public boolean endFrameCapture(long devicePointer, long windowHandle) {
        return false;
    }

    @Override
    public boolean discardFrameCapture(long devicePointer, long windowHandle) {
        return false;
    }

    @Override
    public void setCaptureTitle(String title) {}

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, String value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, boolean value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, int value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, long value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, float value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, double value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult clearObjectAnnotation(long devicePointer, long objectPtr, String key) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setGLObjectAnnotation(
            long devicePointer, int glIdentifier, int glName, String key, String value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult clearGLObjectAnnotation(long devicePointer, int glIdentifier, int glName, String key) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, String value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, boolean value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, int value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, long value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, float value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, double value) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, float... vector) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, int... vector) {
        return AnnotationResult.UNSUPPORTED;
    }

    @Override
    public AnnotationResult clearCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key) {
        return AnnotationResult.UNSUPPORTED;
    }
}
