package net.morphismmc.jgdt.renderdoc;

/**
 * Package-private thin JNI ABI wrapper for {@code jgdt_renderdoc}.
 */
final class RenderDocNatives {

    static final String LIBRARY_NAME = "jgdt_renderdoc";

    private RenderDocNatives() {}

    static boolean ensureLoaded() {
        return NativeLoader.load(LIBRARY_NAME);
    }

    static boolean isFfmActive() {
        return false;
    }

    static native long nativeAttach();

    static native long nativeLoad(String explicitPath);

    static native boolean nativeEnableVulkanImplicitLayer();

    static native long nativeDevicePointerFromVkInstance(long vkInstance);

    static native void nativeGetApiVersion(long handle, int[] outVersion3);

    static native boolean nativeSetCaptureOptionU32(long handle, int option, int value);

    static native boolean nativeSetCaptureOptionF32(long handle, int option, float value);

    static native int nativeGetCaptureOptionU32(long handle, int option);

    static native float nativeGetCaptureOptionF32(long handle, int option);

    static native void nativeSetFocusToggleKeys(long handle, int[] keys);

    static native void nativeSetCaptureKeys(long handle, int[] keys);

    static native int nativeGetOverlayBits(long handle);

    static native void nativeMaskOverlayBits(long handle, int andMask, int orMask);

    static native void nativeRemoveHooks(long handle);

    static native void nativeUnloadCrashHandler(long handle);

    static native void nativeSetCaptureFilePathTemplate(long handle, String pathTemplate);

    static native String nativeGetCaptureFilePathTemplate(long handle);

    static native int nativeGetNumCaptures(long handle);

    static native String nativeGetCapture(long handle, int index, long[] outTimestamp1);

    static native void nativeSetCaptureFileComments(long handle, String filePath, String comments);

    static native boolean nativeIsTargetControlConnected(long handle);

    static native int nativeLaunchReplayUI(long handle, boolean connectTargetControl, String cmdline);

    static native boolean nativeShowReplayUI(long handle);

    static native void nativeSetActiveWindow(long handle, long device, long wndHandle);

    static native void nativeTriggerCapture(long handle);

    static native void nativeTriggerMultiFrameCapture(long handle, int numFrames);

    static native void nativeStartFrameCapture(long handle, long device, long wndHandle);

    static native boolean nativeIsFrameCapturing(long handle);

    static native boolean nativeEndFrameCapture(long handle, long device, long wndHandle);

    static native boolean nativeDiscardFrameCapture(long handle, long device, long wndHandle);

    static native void nativeSetCaptureTitle(long handle, String title);

    static native int nativeSetObjectAnnotationString(
            long handle, long device, long objectPtr, String key, String value);

    static native int nativeSetObjectAnnotationBool(
            long handle, long device, long objectPtr, String key, boolean value);

    static native int nativeSetObjectAnnotationInt(long handle, long device, long objectPtr, String key, int value);

    static native int nativeSetObjectAnnotationLong(long handle, long device, long objectPtr, String key, long value);

    static native int nativeSetObjectAnnotationFloat(long handle, long device, long objectPtr, String key, float value);

    static native int nativeSetObjectAnnotationDouble(
            long handle, long device, long objectPtr, String key, double value);

    static native int nativeClearObjectAnnotation(long handle, long device, long objectPtr, String key);

    static native int nativeSetGLObjectAnnotationString(
            long handle, long device, int glIdentifier, int glName, String key, String value);

    static native int nativeClearGLObjectAnnotation(long handle, long device, int glIdentifier, int glName, String key);

    static native int nativeSetCommandAnnotationString(
            long handle, long device, long queueOrCmdBuf, String key, String value);

    static native int nativeSetCommandAnnotationBool(
            long handle, long device, long queueOrCmdBuf, String key, boolean value);

    static native int nativeSetCommandAnnotationInt(
            long handle, long device, long queueOrCmdBuf, String key, int value);

    static native int nativeSetCommandAnnotationLong(
            long handle, long device, long queueOrCmdBuf, String key, long value);

    static native int nativeSetCommandAnnotationFloat(
            long handle, long device, long queueOrCmdBuf, String key, float value);

    static native int nativeSetCommandAnnotationDouble(
            long handle, long device, long queueOrCmdBuf, String key, double value);

    static native int nativeSetCommandAnnotationFloatVec(
            long handle, long device, long queueOrCmdBuf, String key, float[] vec);

    static native int nativeSetCommandAnnotationIntVec(
            long handle, long device, long queueOrCmdBuf, String key, int[] vec);

    static native int nativeClearCommandAnnotation(long handle, long device, long queueOrCmdBuf, String key);
}
