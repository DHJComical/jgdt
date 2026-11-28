package net.morphismmc.jgdt.pix;

final class NoOpPix implements Pix {

    static final NoOpPix INSTANCE = new NoOpPix();

    private NoOpPix() {}

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void beginEvent(long color, String name) {}

    @Override
    public void endEvent() {}

    @Override
    public void setMarker(long color, String name) {}

    @Override
    public void reportCounter(String name, float value) {}

    @Override
    public int beginCapture(int captureFlags, String fileName) {
        return -1;
    }

    @Override
    public int endCapture(boolean discard) {
        return -1;
    }

    @Override
    public int getCaptureState() {
        return 0;
    }

    @Override
    public int gpuCaptureNextFrames(String fileName, int numFrames) {
        return -1;
    }

    @Override
    public int setTargetWindow(long hwnd) {
        return -1;
    }
}
