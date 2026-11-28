package net.morphismmc.jgdt.tracy;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Java 25+ Panama FFM replacement for {@code TracyNatives}, loaded from
 * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via
 * {@code SymbolLookup.libraryLookup} and all calls are critical downcalls.
 */
final class TracyNatives {

    static final String LIBRARY_NAME = "jgdt_tracy";

    static final ThreadLocal<long[]> ZONE_CTX_SCRATCH = new ThreadLocal<long[]>() {
        @Override
        protected long[] initialValue() {
            return new long[2];
        }
    };

    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena SHARED_ARENA = Arena.ofAuto();
    private static final SymbolLookup LOOKUP = initLookup();

    private static final MethodHandle MH_IS_CONNECTED =
            downcall("jgdt_tracy_is_connected", FunctionDescriptor.of(ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GET_TIME =
            downcall("jgdt_tracy_get_time", FunctionDescriptor.of(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_INTERN_STRING = downcall(
            "jgdt_tracy_intern_string_utf8", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_ALLOC_SRCLOC = downcall(
            "jgdt_tracy_alloc_source_location_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_ZONE_BEGIN_RAW =
            downcall("jgdt_tracy_zone_begin_raw", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_ZONE_END_RAW =
            downcall("jgdt_tracy_zone_end_raw", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_ZONE_BEGIN = downcall(
            "jgdt_tracy_zone_begin",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle MH_ZONE_END = downcall(
            "jgdt_tracy_zone_end",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_ZONE_TEXT = downcall(
            "jgdt_tracy_zone_text",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_ZONE_NAME = downcall(
            "jgdt_tracy_zone_name",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_ZONE_COLOR = downcall(
            "jgdt_tracy_zone_color",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_ZONE_VALUE = downcall(
            "jgdt_tracy_zone_value",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_MARK =
            downcall("jgdt_tracy_frame_mark_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_FRAME_MARK_PTR =
            downcall("jgdt_tracy_frame_mark_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_MARK_START =
            downcall("jgdt_tracy_frame_mark_start_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_FRAME_MARK_START_PTR =
            downcall("jgdt_tracy_frame_mark_start_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_MARK_END =
            downcall("jgdt_tracy_frame_mark_end_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_FRAME_MARK_END_PTR =
            downcall("jgdt_tracy_frame_mark_end_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_IMAGE_PTR = downcall(
            "jgdt_tracy_frame_image_ptr",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_PLOT_DOUBLE = downcall(
            "jgdt_tracy_plot_double_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE));
    private static final MethodHandle MH_PLOT_DOUBLE_PTR = downcall(
            "jgdt_tracy_plot_double_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_DOUBLE));
    private static final MethodHandle MH_PLOT_FLOAT = downcall(
            "jgdt_tracy_plot_float_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT));
    private static final MethodHandle MH_PLOT_FLOAT_PTR = downcall(
            "jgdt_tracy_plot_float_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_FLOAT));
    private static final MethodHandle MH_PLOT_LONG = downcall(
            "jgdt_tracy_plot_long_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_PLOT_LONG_PTR = downcall(
            "jgdt_tracy_plot_long_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_PLOT_CONFIG = downcall(
            "jgdt_tracy_plot_config_utf8",
            FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_PLOT_CONFIG_PTR = downcall(
            "jgdt_tracy_plot_config_ptr",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_MESSAGE =
            downcall("jgdt_tracy_message_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_MESSAGE_SEVERITY = downcall(
            "jgdt_tracy_message_severity_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_APP_INFO =
            downcall("jgdt_tracy_app_info_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_SET_THREAD_NAME =
            downcall("jgdt_tracy_set_thread_name_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_FIBER_ENTER =
            downcall("jgdt_tracy_fiber_enter_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_FIBER_LEAVE = downcall("jgdt_tracy_fiber_leave", FunctionDescriptor.ofVoid());
    private static final MethodHandle MH_MEM_ALLOC = downcall(
            "jgdt_tracy_memory_alloc", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MEM_FREE =
            downcall("jgdt_tracy_memory_free", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MEM_ALLOC_NAMED = downcall(
            "jgdt_tracy_memory_alloc_named_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_MEM_ALLOC_NAMED_PTR = downcall(
            "jgdt_tracy_memory_alloc_named_ptr",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MEM_FREE_NAMED = downcall(
            "jgdt_tracy_memory_free_named_utf8", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_MEM_FREE_NAMED_PTR = downcall(
            "jgdt_tracy_memory_free_named_ptr",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MEM_DISCARD =
            downcall("jgdt_tracy_memory_discard_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_MEM_DISCARD_PTR =
            downcall("jgdt_tracy_memory_discard_ptr", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_ANNOUNCE =
            downcall("jgdt_tracy_lock_announce", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_TERMINATE =
            downcall("jgdt_tracy_lock_terminate", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_BEFORE_LOCK =
            downcall("jgdt_tracy_lock_before_lock", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_AFTER_LOCK =
            downcall("jgdt_tracy_lock_after_lock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_BEFORE_UNLOCK =
            downcall("jgdt_tracy_lock_before_unlock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOCK_AFTER_TRY_LOCK = downcall(
            "jgdt_tracy_lock_after_try_lock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_LOCK_CUSTOM_NAME = downcall(
            "jgdt_tracy_lock_custom_name", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_SHARED_LOCK_ANNOUNCE = downcall(
            "jgdt_tracy_shared_lock_announce", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_TERMINATE =
            downcall("jgdt_tracy_shared_lock_terminate", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_BEFORE_LOCK = downcall(
            "jgdt_tracy_shared_lock_before_lock", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_AFTER_LOCK =
            downcall("jgdt_tracy_shared_lock_after_lock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_BEFORE_UNLOCK =
            downcall("jgdt_tracy_shared_lock_before_unlock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_AFTER_TRY_LOCK = downcall(
            "jgdt_tracy_shared_lock_after_try_lock",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SHARED_LOCK_BEFORE_SHARED = downcall(
            "jgdt_tracy_shared_lock_before_shared_lock",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_AFTER_SHARED =
            downcall("jgdt_tracy_shared_lock_after_shared_lock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_BEFORE_SHARED_UNLOCK =
            downcall("jgdt_tracy_shared_lock_before_shared_unlock", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SHARED_LOCK_AFTER_TRY_SHARED = downcall(
            "jgdt_tracy_shared_lock_after_try_shared_lock",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SHARED_LOCK_CUSTOM_NAME = downcall(
            "jgdt_tracy_shared_lock_custom_name",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_GPU_NEW_CONTEXT = downcall(
            "jgdt_tracy_gpu_new_context",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_FLOAT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GPU_CONTEXT_NAME = downcall(
            "jgdt_tracy_gpu_context_name", FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle MH_GPU_ZONE_BEGIN = downcall(
            "jgdt_tracy_gpu_zone_begin",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GPU_ZONE_END =
            downcall("jgdt_tracy_gpu_zone_end", FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GPU_TIME = downcall(
            "jgdt_tracy_gpu_time",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GPU_CALIBRATION = downcall(
            "jgdt_tracy_gpu_calibration",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GPU_TIME_SYNC = downcall(
            "jgdt_tracy_gpu_time_sync", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));

    private static final boolean FFM_ACTIVE = allResolved(
            MH_IS_CONNECTED,
            MH_GET_TIME,
            MH_INTERN_STRING,
            MH_ALLOC_SRCLOC,
            MH_ZONE_BEGIN_RAW,
            MH_ZONE_END_RAW,
            MH_ZONE_BEGIN,
            MH_ZONE_END,
            MH_ZONE_TEXT,
            MH_ZONE_NAME,
            MH_ZONE_COLOR,
            MH_ZONE_VALUE,
            MH_FRAME_MARK,
            MH_FRAME_MARK_PTR,
            MH_FRAME_MARK_START,
            MH_FRAME_MARK_START_PTR,
            MH_FRAME_MARK_END,
            MH_FRAME_MARK_END_PTR,
            MH_FRAME_IMAGE_PTR,
            MH_PLOT_DOUBLE,
            MH_PLOT_DOUBLE_PTR,
            MH_PLOT_FLOAT,
            MH_PLOT_FLOAT_PTR,
            MH_PLOT_LONG,
            MH_PLOT_LONG_PTR,
            MH_PLOT_CONFIG,
            MH_PLOT_CONFIG_PTR,
            MH_MESSAGE,
            MH_MESSAGE_SEVERITY,
            MH_APP_INFO,
            MH_SET_THREAD_NAME,
            MH_FIBER_ENTER,
            MH_FIBER_LEAVE,
            MH_MEM_ALLOC,
            MH_MEM_FREE,
            MH_MEM_ALLOC_NAMED,
            MH_MEM_ALLOC_NAMED_PTR,
            MH_MEM_FREE_NAMED,
            MH_MEM_FREE_NAMED_PTR,
            MH_MEM_DISCARD,
            MH_MEM_DISCARD_PTR,
            MH_LOCK_ANNOUNCE,
            MH_LOCK_TERMINATE,
            MH_LOCK_BEFORE_LOCK,
            MH_LOCK_AFTER_LOCK,
            MH_LOCK_BEFORE_UNLOCK,
            MH_LOCK_AFTER_TRY_LOCK,
            MH_LOCK_CUSTOM_NAME,
            MH_SHARED_LOCK_ANNOUNCE,
            MH_SHARED_LOCK_TERMINATE,
            MH_SHARED_LOCK_BEFORE_LOCK,
            MH_SHARED_LOCK_AFTER_LOCK,
            MH_SHARED_LOCK_BEFORE_UNLOCK,
            MH_SHARED_LOCK_AFTER_TRY_LOCK,
            MH_SHARED_LOCK_BEFORE_SHARED,
            MH_SHARED_LOCK_AFTER_SHARED,
            MH_SHARED_LOCK_BEFORE_SHARED_UNLOCK,
            MH_SHARED_LOCK_AFTER_TRY_SHARED,
            MH_SHARED_LOCK_CUSTOM_NAME,
            MH_GPU_NEW_CONTEXT,
            MH_GPU_CONTEXT_NAME,
            MH_GPU_ZONE_BEGIN,
            MH_GPU_ZONE_END,
            MH_GPU_TIME,
            MH_GPU_CALIBRATION,
            MH_GPU_TIME_SYNC);

    private TracyNatives() {}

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

    static boolean ensureLoaded() {
        return FFM_ACTIVE;
    }

    static boolean isFfmActive() {
        return FFM_ACTIVE;
    }

    static boolean nativeIsConnected() {
        try {
            return ((int) MH_IS_CONNECTED.invokeExact()) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeGetTime() {
        try {
            return (long) MH_GET_TIME.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeInternString(String value) {
        if (value == null) {
            return 0L;
        }
        Arena arena = SHARED_ARENA;
        try {
            return (long) MH_INTERN_STRING.invokeExact(arena.allocateFrom(value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeAllocSourceLocation(String name, String function, String file, int line, int color) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment nameSeg = name != null ? arena.allocateFrom(name) : MemorySegment.NULL;
            MemorySegment functionSeg = function != null ? arena.allocateFrom(function) : MemorySegment.NULL;
            MemorySegment fileSeg = file != null ? arena.allocateFrom(file) : MemorySegment.NULL;
            return (long) MH_ALLOC_SRCLOC.invokeExact(nameSeg, functionSeg, fileSeg, line, color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeZoneBeginRaw(long srcLocPtr) {
        try {
            return (long) MH_ZONE_BEGIN_RAW.invokeExact(srcLocPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneEndRaw(long token) {
        try {
            MH_ZONE_END_RAW.invokeExact(token);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneBegin(long srcLocPtr, boolean active, long[] outCtx2) {
        if (outCtx2 == null || outCtx2.length < 2) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment buf = arena.allocate(ValueLayout.JAVA_LONG, 2);
            MH_ZONE_BEGIN.invokeExact(srcLocPtr, active ? 1 : 0, buf);
            outCtx2[0] = buf.get(ValueLayout.JAVA_LONG, 0);
            outCtx2[1] = buf.get(ValueLayout.JAVA_LONG, 8);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneEnd(int id, boolean active, long connectionId) {
        try {
            MH_ZONE_END.invokeExact(id, active ? 1 : 0, connectionId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneText(int id, boolean active, long connectionId, String text) {
        if (text == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_ZONE_TEXT.invokeExact(id, active ? 1 : 0, connectionId, arena.allocateFrom(text));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneName(int id, boolean active, long connectionId, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_ZONE_NAME.invokeExact(id, active ? 1 : 0, connectionId, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneColor(int id, boolean active, long connectionId, int color) {
        try {
            MH_ZONE_COLOR.invokeExact(id, active ? 1 : 0, connectionId, color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeZoneValue(int id, boolean active, long connectionId, long value) {
        try {
            MH_ZONE_VALUE.invokeExact(id, active ? 1 : 0, connectionId, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMark(String name) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment nameSeg = name != null ? arena.allocateFrom(name) : MemorySegment.NULL;
            MH_FRAME_MARK.invokeExact(nameSeg);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMarkPtr(long namePtr) {
        try {
            MH_FRAME_MARK_PTR.invokeExact(namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMarkStart(String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_FRAME_MARK_START.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMarkStartPtr(long namePtr) {
        try {
            MH_FRAME_MARK_START_PTR.invokeExact(namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMarkEnd(String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_FRAME_MARK_END.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameMarkEndPtr(long namePtr) {
        try {
            MH_FRAME_MARK_END_PTR.invokeExact(namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameImagePtr(long ptr, int width, int height, int offset, boolean flip) {
        try {
            MH_FRAME_IMAGE_PTR.invokeExact(ptr, width, height, offset, flip ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameImageBuffer(ByteBuffer directBuf, int width, int height, int offset, boolean flip) {
        if (directBuf == null
                || !directBuf.isDirect()
                || width <= 0
                || height <= 0
                || directBuf.capacity() < (long) width * height * 4L) {
            return;
        }
        try {
            MH_FRAME_IMAGE_PTR.invokeExact(
                    MemorySegment.ofBuffer(directBuf).address(), width, height, offset, flip ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameImageBytes(byte[] rgbaBytes, int width, int height, int offset, boolean flip) {
        if (rgbaBytes == null || width <= 0 || height <= 0 || rgbaBytes.length < (long) width * height * 4L) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment buf = arena.allocateFrom(ValueLayout.JAVA_BYTE, rgbaBytes);
            MH_FRAME_IMAGE_PTR.invokeExact(buf.address(), width, height, offset, flip ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotDouble(String name, double value) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_PLOT_DOUBLE.invokeExact(arena.allocateFrom(name), value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotDoublePtr(long namePtr, double value) {
        try {
            MH_PLOT_DOUBLE_PTR.invokeExact(namePtr, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotFloat(String name, float value) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_PLOT_FLOAT.invokeExact(arena.allocateFrom(name), value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotFloatPtr(long namePtr, float value) {
        try {
            MH_PLOT_FLOAT_PTR.invokeExact(namePtr, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotLong(String name, long value) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_PLOT_LONG.invokeExact(arena.allocateFrom(name), value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotLongPtr(long namePtr, long value) {
        try {
            MH_PLOT_LONG_PTR.invokeExact(namePtr, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotConfig(String name, int format, boolean step, boolean fill, int color) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_PLOT_CONFIG.invokeExact(arena.allocateFrom(name), format, step ? 1 : 0, fill ? 1 : 0, color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePlotConfigPtr(long namePtr, int format, boolean step, boolean fill, int color) {
        try {
            MH_PLOT_CONFIG_PTR.invokeExact(namePtr, format, step ? 1 : 0, fill ? 1 : 0, color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMessage(String text, int color) {
        if (text == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_MESSAGE.invokeExact(arena.allocateFrom(text), color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMessageSeverity(int severity, String text, int color) {
        if (text == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_MESSAGE_SEVERITY.invokeExact(severity, arena.allocateFrom(text), color);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeAppInfo(String text) {
        if (text == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_APP_INFO.invokeExact(arena.allocateFrom(text));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetThreadName(String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_THREAD_NAME.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFiberEnter(String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_FIBER_ENTER.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFiberLeave() {
        try {
            MH_FIBER_LEAVE.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryAlloc(long ptr, long size) {
        try {
            MH_MEM_ALLOC.invokeExact(ptr, size);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryFree(long ptr) {
        try {
            MH_MEM_FREE.invokeExact(ptr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryAllocNamed(long ptr, long size, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_MEM_ALLOC_NAMED.invokeExact(ptr, size, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryAllocNamedPtr(long ptr, long size, long namePtr) {
        try {
            MH_MEM_ALLOC_NAMED_PTR.invokeExact(ptr, size, namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryFreeNamed(long ptr, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_MEM_FREE_NAMED.invokeExact(ptr, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryFreeNamedPtr(long ptr, long namePtr) {
        try {
            MH_MEM_FREE_NAMED_PTR.invokeExact(ptr, namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryDiscard(String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_MEM_DISCARD.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMemoryDiscardPtr(long namePtr) {
        try {
            MH_MEM_DISCARD_PTR.invokeExact(namePtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeLockAnnounce(long srcLocPtr) {
        try {
            return (long) MH_LOCK_ANNOUNCE.invokeExact(srcLocPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeLockTerminate(long lockPtr) {
        try {
            MH_LOCK_TERMINATE.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeLockBeforeLock(long lockPtr) {
        try {
            return ((int) MH_LOCK_BEFORE_LOCK.invokeExact(lockPtr)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeLockAfterLock(long lockPtr) {
        try {
            MH_LOCK_AFTER_LOCK.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeLockBeforeUnlock(long lockPtr) {
        try {
            MH_LOCK_BEFORE_UNLOCK.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeLockAfterTryLock(long lockPtr, boolean acquired) {
        try {
            MH_LOCK_AFTER_TRY_LOCK.invokeExact(lockPtr, acquired ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeLockCustomName(long lockPtr, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_LOCK_CUSTOM_NAME.invokeExact(lockPtr, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeSharedLockAnnounce(long srcLocPtr) {
        try {
            return (long) MH_SHARED_LOCK_ANNOUNCE.invokeExact(srcLocPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockTerminate(long lockPtr) {
        try {
            MH_SHARED_LOCK_TERMINATE.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeSharedLockBeforeLock(long lockPtr) {
        try {
            return ((int) MH_SHARED_LOCK_BEFORE_LOCK.invokeExact(lockPtr)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockAfterLock(long lockPtr) {
        try {
            MH_SHARED_LOCK_AFTER_LOCK.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockBeforeUnlock(long lockPtr) {
        try {
            MH_SHARED_LOCK_BEFORE_UNLOCK.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockAfterTryLock(long lockPtr, boolean acquired) {
        try {
            MH_SHARED_LOCK_AFTER_TRY_LOCK.invokeExact(lockPtr, acquired ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeSharedLockBeforeSharedLock(long lockPtr) {
        try {
            return ((int) MH_SHARED_LOCK_BEFORE_SHARED.invokeExact(lockPtr)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockAfterSharedLock(long lockPtr) {
        try {
            MH_SHARED_LOCK_AFTER_SHARED.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockBeforeSharedUnlock(long lockPtr) {
        try {
            MH_SHARED_LOCK_BEFORE_SHARED_UNLOCK.invokeExact(lockPtr);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockAfterTrySharedLock(long lockPtr, boolean acquired) {
        try {
            MH_SHARED_LOCK_AFTER_TRY_SHARED.invokeExact(lockPtr, acquired ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSharedLockCustomName(long lockPtr, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_SHARED_LOCK_CUSTOM_NAME.invokeExact(lockPtr, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuNewContext(long gpuTime, float period, byte contextId, byte flags, byte type) {
        try {
            MH_GPU_NEW_CONTEXT.invokeExact(gpuTime, period, (int) contextId, (int) flags, (int) type);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuContextName(byte contextId, String name) {
        if (name == null) {
            return;
        }
        Arena arena = SHARED_ARENA;
        try {
            MH_GPU_CONTEXT_NAME.invokeExact((int) contextId, arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuZoneBegin(long srcLocPtr, short queryId, byte contextId) {
        try {
            MH_GPU_ZONE_BEGIN.invokeExact(srcLocPtr, (int) queryId, (int) contextId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuZoneEnd(short queryId, byte contextId) {
        try {
            MH_GPU_ZONE_END.invokeExact((int) queryId, (int) contextId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuTime(long gpuTime, short queryId, byte contextId) {
        try {
            MH_GPU_TIME.invokeExact(gpuTime, (int) queryId, (int) contextId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuCalibration(long gpuTime, long cpuDelta, byte contextId) {
        try {
            MH_GPU_CALIBRATION.invokeExact(gpuTime, cpuDelta, (int) contextId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGpuTimeSync(long gpuTime, byte contextId) {
        try {
            MH_GPU_TIME_SYNC.invokeExact(gpuTime, (int) contextId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
