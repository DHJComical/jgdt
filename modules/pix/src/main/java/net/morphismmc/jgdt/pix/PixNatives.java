package net.morphismmc.jgdt.pix;

final class PixNatives {

    static final String LIBRARY_NAME = "jgdt_pix";

    private PixNatives() {}

    static boolean ensureLoaded() {
        return NativeLoader.load(LIBRARY_NAME);
    }

    static boolean isFfmActive() {
        return false;
    }

    static native long nativeAttach();

    static native long nativeLoad(String explicitPath);

    static native boolean nativeLoadCapturer(boolean gpuCapturer);

    static native void nativeBeginEvent(long handle, long color, String name);

    static native void nativeEndEvent(long handle);

    static native void nativeSetMarker(long handle, long color, String name);

    static native void nativeReportCounter(long handle, String name, float value);

    static native int nativeBeginCapture(long handle, int flags, String fileName);

    static native int nativeEndCapture(long handle, boolean discard);

    static native int nativeGetCaptureState(long handle);

    static native int nativeGpuCaptureNextFrames(long handle, String fileName, int numFrames);

    static native int nativeSetTargetWindow(long handle, long hwnd);
}
