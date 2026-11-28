package net.morphismmc.jgdt.pix;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Java 25+ Panama FFM replacement for {@code PixNatives}, loaded from
 * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via
 * {@code SymbolLookup.libraryLookup} and all calls are critical downcalls.
 */
final class PixNatives {

    static final String LIBRARY_NAME = "jgdt_pix";

    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena SHARED_ARENA = Arena.ofAuto();
    private static final SymbolLookup LOOKUP = initLookup();

    private static final MethodHandle MH_ATTACH =
            downcall("jgdt_pix_attach", FunctionDescriptor.of(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOAD =
            downcall("jgdt_pix_load_utf16", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_LOAD_CAPTURER =
            downcall("jgdt_pix_load_capturer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_BEGIN_EVENT = downcall(
            "jgdt_pix_begin_event_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_END_EVENT =
            downcall("jgdt_pix_end_event", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SET_MARKER = downcall(
            "jgdt_pix_set_marker_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_REPORT_COUNTER = downcall(
            "jgdt_pix_report_counter_utf16",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT));
    private static final MethodHandle MH_BEGIN_CAPTURE = downcall(
            "jgdt_pix_begin_capture_utf16",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle MH_END_CAPTURE = downcall(
            "jgdt_pix_end_capture",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GET_CAPTURE_STATE =
            downcall("jgdt_pix_get_capture_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_GPU_CAPTURE_NEXT_FRAMES = downcall(
            "jgdt_pix_gpu_capture_next_frames_utf16",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SET_TARGET_WINDOW = downcall(
            "jgdt_pix_set_target_window",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));

    private static final boolean FFM_ACTIVE = allResolved(
            MH_ATTACH,
            MH_LOAD,
            MH_LOAD_CAPTURER,
            MH_BEGIN_EVENT,
            MH_END_EVENT,
            MH_SET_MARKER,
            MH_REPORT_COUNTER,
            MH_BEGIN_CAPTURE,
            MH_END_CAPTURE,
            MH_GET_CAPTURE_STATE,
            MH_GPU_CAPTURE_NEXT_FRAMES,
            MH_SET_TARGET_WINDOW);

    private PixNatives() {}

    private static SymbolLookup initLookup() {
        try {
            Path path = NativeLoader.resolveLibraryPath(LIBRARY_NAME);
            if (path != null) {
                return SymbolLookup.libraryLookup(path, Arena.global());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static MethodHandle downcall(String symbol, FunctionDescriptor descriptor) {
        if (LOOKUP == null) {
            return null;
        }
        Optional<MemorySegment> addr = LOOKUP.find(symbol);
        if (addr.isEmpty()) {
            return null;
        }
        return LINKER.downcallHandle(addr.get(), descriptor, Linker.Option.critical(false));
    }

    private static boolean allResolved(MethodHandle... handles) {
        for (MethodHandle handle : handles) {
            if (handle == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * Encodes the string as NUL-terminated UTF-16LE matching Windows {@code wchar_t}.
     */
    private static MemorySegment utf16(Arena arena, String value) {
        byte[] bytes = (value + "\0").getBytes(StandardCharsets.UTF_16LE);
        return arena.allocateFrom(ValueLayout.JAVA_BYTE, bytes);
    }

    static boolean ensureLoaded() {
        return FFM_ACTIVE;
    }

    static boolean isFfmActive() {
        return FFM_ACTIVE;
    }

    static long nativeAttach() {
        try {
            return (long) MH_ATTACH.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeLoad(String explicitPath) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment path = explicitPath != null ? utf16(arena, explicitPath) : MemorySegment.NULL;
            return (long) MH_LOAD.invokeExact(path);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeLoadCapturer(boolean gpuCapturer) {
        try {
            return ((int) MH_LOAD_CAPTURER.invokeExact(gpuCapturer ? 1 : 0)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeBeginEvent(long handle, long color, String name) {
        Arena arena = SHARED_ARENA;
        try {
            MH_BEGIN_EVENT.invokeExact(handle, color, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeEndEvent(long handle) {
        try {
            MH_END_EVENT.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetMarker(long handle, long color, String name) {
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_MARKER.invokeExact(handle, color, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeReportCounter(long handle, String name, float value) {
        Arena arena = SHARED_ARENA;
        try {
            MH_REPORT_COUNTER.invokeExact(handle, utf16(arena, name), value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeBeginCapture(long handle, int flags, String fileName) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment file = fileName != null ? utf16(arena, fileName) : MemorySegment.NULL;
            return (int) MH_BEGIN_CAPTURE.invokeExact(handle, flags, file);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeEndCapture(long handle, boolean discard) {
        try {
            return (int) MH_END_CAPTURE.invokeExact(handle, discard ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeGetCaptureState(long handle) {
        try {
            return (int) MH_GET_CAPTURE_STATE.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeGpuCaptureNextFrames(long handle, String fileName, int numFrames) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_GPU_CAPTURE_NEXT_FRAMES.invokeExact(handle, utf16(arena, fileName), numFrames);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetTargetWindow(long handle, long hwnd) {
        try {
            return (int) MH_SET_TARGET_WINDOW.invokeExact(handle, hwnd);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
