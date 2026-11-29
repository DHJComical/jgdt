package net.morphismmc.jgdt.pix;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Java 8+ bindings for Microsoft WinPixEventRuntime (PIX on Windows).
 *
 * <p>On non-Windows platforms or when {@code WinPixEventRuntime.dll} is not present,
 * all entry points return a safe no-op instance.</p>
 */
public interface Pix {

    int CAPTURE_TIMING = 1 << 0;
    int CAPTURE_GPU = 1 << 1;

    String PIX_PATH_PROPERTY = "jgdt.pix.path";
    String PIX_PATH_ENV = "PIX_PATH";
    String JGDT_PIX_PATH_ENV = "JGDT_PIX_PATH";

    static Pix attach() {
        if (!PixNatives.ensureLoaded()) {
            return NoOpPix.INSTANCE;
        }
        long handle = PixNatives.nativeAttach();
        return handle != 0L ? new ActivePix(handle) : NoOpPix.INSTANCE;
    }

    static Pix load() {
        if (!PixNatives.ensureLoaded()) {
            return NoOpPix.INSTANCE;
        }
        long attached = PixNatives.nativeAttach();
        if (attached != 0L) {
            return new ActivePix(attached);
        }
        String candidate = System.getProperty(PIX_PATH_PROPERTY);
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(JGDT_PIX_PATH_ENV);
        }
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(PIX_PATH_ENV);
        }
        if (candidate != null && !candidate.trim().isEmpty()) {
            long handle = PixNatives.nativeLoadPath(candidate.trim());
            if (handle != 0L) {
                return new ActivePix(handle);
            }
        }
        long handle = PixNatives.nativeLoadDefault();
        return handle != 0L ? new ActivePix(handle) : NoOpPix.INSTANCE;
    }

    static Pix load(Path libraryOrDir) {
        Objects.requireNonNull(libraryOrDir, "libraryOrDir");
        if (!PixNatives.ensureLoaded()) {
            return NoOpPix.INSTANCE;
        }
        long handle = PixNatives.nativeLoadPath(libraryOrDir.toAbsolutePath().toString());
        return handle != 0L ? new ActivePix(handle) : NoOpPix.INSTANCE;
    }

    static boolean loadGpuCapturer() {
        return PixNatives.ensureLoaded() && PixNatives.nativeLoadCapturer(true);
    }

    static boolean loadTimingCapturer() {
        return PixNatives.ensureLoaded() && PixNatives.nativeLoadCapturer(false);
    }

    static Pix noOp() {
        return NoOpPix.INSTANCE;
    }

    static boolean isFfmActive() {
        return PixNatives.ensureLoaded() && PixNatives.isFfmActive();
    }

    static long rgb(int red, int green, int blue) {
        return argb(0xFF, red, green, blue);
    }

    static long argb(int alpha, int red, int green, int blue) {
        return ((long) (alpha & 0xFF) << 24)
                | ((long) (red & 0xFF) << 16)
                | ((long) (green & 0xFF) << 8)
                | (long) (blue & 0xFF);
    }

    /**
     * Tag bit marking {@link #colorIndex(int)} values. Bit 32 is unreachable
     * by 32-bit ARGB colors from {@link #rgb(int, int, int)}; the native layer
     * strips it and encodes the index into the event metadata byte.
     */
    long COLOR_INDEX_TAG = 1L << 32;

    static long colorIndex(int index) {
        return COLOR_INDEX_TAG | (index & 0x7L);
    }

    boolean isAvailable();

    void beginEvent(long color, String name);

    default void beginEvent(String name) {
        beginEvent(rgb(255, 255, 255), name);
    }

    void endEvent();

    default PixEventScope event(long color, String name) {
        if (name == null || !isAvailable()) {
            return PixEventScope.NO_OP;
        }
        beginEvent(color, name);
        return new PixEventScope(this);
    }

    default PixEventScope event(String name) {
        return event(rgb(255, 255, 255), name);
    }

    void setMarker(long color, String name);

    default void setMarker(String name) {
        setMarker(rgb(255, 255, 255), name);
    }

    void reportCounter(String name, float value);

    int beginCapture(int captureFlags, String fileName);

    int endCapture(boolean discard);

    int getCaptureState();

    int gpuCaptureNextFrames(String fileName, int numFrames);

    int setTargetWindow(long hwnd);
}
