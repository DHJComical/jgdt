package net.morphismmc.jgdt.renderdoc;

import java.util.Objects;
import java.util.Optional;

final class ActiveRenderDoc implements RenderDoc {

    private static final int TYPE_EMPTY = 0;
    private static final int TYPE_BOOL = 1;
    private static final int TYPE_INT32 = 2;
    private static final int TYPE_INT64 = 4;
    private static final int TYPE_FLOAT = 6;
    private static final int TYPE_DOUBLE = 7;

    private final long handle;

    ActiveRenderDoc(long handle) {
        if (handle == 0L) {
            throw new IllegalArgumentException("handle must not be 0");
        }
        this.handle = handle;
    }

    private static int[] toNativeKeys(InputButton[] keys) {
        if (keys == null || keys.length == 0) {
            return null;
        }
        int[] nativeKeys = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            nativeKeys[i] = Objects.requireNonNull(keys[i], "keys[" + i + "]").nativeValue();
        }
        return nativeKeys;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public ApiVersion getApiVersion() {
        int[] ver = new int[3];
        RenderDocNatives.nativeGetApiVersion(handle, ver);
        return new ApiVersion(ver[0], ver[1], ver[2]);
    }

    @Override
    public boolean setCaptureOptionU32(CaptureOption option, int value) {
        Objects.requireNonNull(option, "option");
        return RenderDocNatives.nativeSetCaptureOptionU32(handle, option.nativeValue(), value);
    }

    @Override
    public boolean setCaptureOptionF32(CaptureOption option, float value) {
        Objects.requireNonNull(option, "option");
        return RenderDocNatives.nativeSetCaptureOptionF32(handle, option.nativeValue(), value);
    }

    @Override
    public int getCaptureOptionU32(CaptureOption option) {
        Objects.requireNonNull(option, "option");
        return RenderDocNatives.nativeGetCaptureOptionU32(handle, option.nativeValue());
    }

    @Override
    public float getCaptureOptionF32(CaptureOption option) {
        Objects.requireNonNull(option, "option");
        return RenderDocNatives.nativeGetCaptureOptionF32(handle, option.nativeValue());
    }

    @Override
    public void setFocusToggleKeys(InputButton... keys) {
        RenderDocNatives.nativeSetFocusToggleKeys(handle, toNativeKeys(keys));
    }

    @Override
    public void setCaptureKeys(InputButton... keys) {
        RenderDocNatives.nativeSetCaptureKeys(handle, toNativeKeys(keys));
    }

    @Override
    public int getOverlayBits() {
        return RenderDocNatives.nativeGetOverlayBits(handle);
    }

    @Override
    public void maskOverlayBits(int andMask, int orMask) {
        RenderDocNatives.nativeMaskOverlayBits(handle, andMask, orMask);
    }

    @Override
    public void removeHooks() {
        RenderDocNatives.nativeRemoveHooks(handle);
    }

    @Override
    public void unloadCrashHandler() {
        RenderDocNatives.nativeUnloadCrashHandler(handle);
    }

    @Override
    public String getCaptureFilePathTemplate() {
        return RenderDocNatives.nativeGetCaptureFilePathTemplate(handle);
    }

    @Override
    public void setCaptureFilePathTemplate(String pathTemplate) {
        if (pathTemplate != null) {
            RenderDocNatives.nativeSetCaptureFilePathTemplate(handle, pathTemplate);
        }
    }

    @Override
    public int getNumCaptures() {
        return RenderDocNatives.nativeGetNumCaptures(handle);
    }

    @Override
    public Optional<CaptureInfo> getCapture(int index) {
        if (index < 0) {
            return Optional.empty();
        }
        long[] timestamp = new long[1];
        String path = RenderDocNatives.nativeGetCapture(handle, index, timestamp);
        if (path == null) {
            return Optional.empty();
        }
        return Optional.of(new CaptureInfo(path, timestamp[0]));
    }

    @Override
    public void setCaptureFileComments(String filePath, String comments) {
        RenderDocNatives.nativeSetCaptureFileComments(handle, filePath, comments == null ? "" : comments);
    }

    @Override
    public boolean isTargetControlConnected() {
        return RenderDocNatives.nativeIsTargetControlConnected(handle);
    }

    @Override
    public int launchReplayUI(boolean connectTargetControl, String cmdline) {
        return RenderDocNatives.nativeLaunchReplayUI(handle, connectTargetControl, cmdline);
    }

    @Override
    public boolean showReplayUI() {
        return RenderDocNatives.nativeShowReplayUI(handle);
    }

    @Override
    public void setActiveWindow(long devicePointer, long windowHandle) {
        RenderDocNatives.nativeSetActiveWindow(handle, devicePointer, windowHandle);
    }

    @Override
    public void triggerCapture() {
        RenderDocNatives.nativeTriggerCapture(handle);
    }

    @Override
    public void triggerMultiFrameCapture(int numFrames) {
        RenderDocNatives.nativeTriggerMultiFrameCapture(handle, numFrames);
    }

    @Override
    public void startFrameCapture(long devicePointer, long windowHandle) {
        RenderDocNatives.nativeStartFrameCapture(handle, devicePointer, windowHandle);
    }

    @Override
    public boolean isFrameCapturing() {
        return RenderDocNatives.nativeIsFrameCapturing(handle);
    }

    @Override
    public boolean endFrameCapture(long devicePointer, long windowHandle) {
        return RenderDocNatives.nativeEndFrameCapture(handle, devicePointer, windowHandle);
    }

    @Override
    public boolean discardFrameCapture(long devicePointer, long windowHandle) {
        return RenderDocNatives.nativeDiscardFrameCapture(handle, devicePointer, windowHandle);
    }

    @Override
    public void setCaptureTitle(String title) {
        if (title != null) {
            RenderDocNatives.nativeSetCaptureTitle(handle, title);
        }
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, String value) {
        if (key == null || value == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(
                RenderDocNatives.nativeSetObjectAnnotationString(handle, devicePointer, objectPtr, key, value));
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, boolean value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_BOOL, value ? 1L : 0L, 0.0));
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, int value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_INT32, value, 0.0));
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, long value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_INT64, value, 0.0));
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, float value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_FLOAT, 0L, value));
    }

    @Override
    public AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, double value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_DOUBLE, 0L, value));
    }

    @Override
    public AnnotationResult clearObjectAnnotation(long devicePointer, long objectPtr, String key) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetObjectAnnotationScalar(
                handle, devicePointer, objectPtr, key, TYPE_EMPTY, 0L, 0.0));
    }

    @Override
    public AnnotationResult setGLObjectAnnotation(
            long devicePointer, int glIdentifier, int glName, String key, String value) {
        if (key == null || value == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetGLObjectAnnotationString(
                handle, devicePointer, glIdentifier, glName, key, value));
    }

    @Override
    public AnnotationResult clearGLObjectAnnotation(long devicePointer, int glIdentifier, int glName, String key) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(
                RenderDocNatives.nativeClearGLObjectAnnotation(handle, devicePointer, glIdentifier, glName, key));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, String value) {
        if (key == null || value == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationString(
                handle, devicePointer, queueOrCommandBuffer, key, value));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, boolean value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_BOOL, value ? 1L : 0L, 0.0));
    }

    @Override
    public AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, int value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_INT32, value, 0.0));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, long value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_INT64, value, 0.0));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, float value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_FLOAT, 0L, value));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, double value) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_DOUBLE, 0L, value));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, float... vector) {
        if (key == null || vector == null || vector.length < 1 || vector.length > 4) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationFloatVec(
                handle, devicePointer, queueOrCommandBuffer, key, vector));
    }

    @Override
    public AnnotationResult setCommandAnnotation(
            long devicePointer, long queueOrCommandBuffer, String key, int... vector) {
        if (key == null || vector == null || vector.length < 1 || vector.length > 4) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationIntVec(
                handle, devicePointer, queueOrCommandBuffer, key, vector));
    }

    @Override
    public AnnotationResult clearCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key) {
        if (key == null) {
            return AnnotationResult.INVALID_ARGUMENT;
        }
        return AnnotationResult.fromNativeCode(RenderDocNatives.nativeSetCommandAnnotationScalar(
                handle, devicePointer, queueOrCommandBuffer, key, TYPE_EMPTY, 0L, 0.0));
    }
}
