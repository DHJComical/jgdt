package net.morphismmc.jgdt.pix;

final class ActivePix implements Pix {

    private final long handle;

    ActivePix(long handle) {
        this.handle = handle;
    }

    @Override
    public boolean isAvailable() {
        return handle != 0L;
    }

    @Override
    public void beginEvent(long color, String name) {
        if (name != null) {
            PixNatives.nativeBeginEvent(handle, color, name);
        }
    }

    @Override
    public void endEvent() {
        PixNatives.nativeEndEvent(handle);
    }

    @Override
    public void setMarker(long color, String name) {
        if (name != null) {
            PixNatives.nativeSetMarker(handle, color, name);
        }
    }

    @Override
    public void reportCounter(String name, float value) {
        if (name != null) {
            PixNatives.nativeReportCounter(handle, name, value);
        }
    }

    @Override
    public int beginCapture(int captureFlags, String fileName) {
        return PixNatives.nativeBeginCapture(handle, captureFlags, fileName);
    }

    @Override
    public int endCapture(boolean discard) {
        return PixNatives.nativeEndCapture(handle, discard);
    }

    @Override
    public int getCaptureState() {
        return PixNatives.nativeGetCaptureState(handle);
    }

    @Override
    public int gpuCaptureNextFrames(String fileName, int numFrames) {
        return PixNatives.nativeGpuCaptureNextFrames(handle, fileName, numFrames);
    }

    @Override
    public int setTargetWindow(long hwnd) {
        return PixNatives.nativeSetTargetWindow(handle, hwnd);
    }
}
