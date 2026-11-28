package net.morphismmc.jgdt.renderdoc;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Java 25+ Panama FFM replacement for {@code RenderDocNatives}, loaded from
 * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via
 * {@code SymbolLookup.libraryLookup} and all calls are critical downcalls.
 */
final class RenderDocNatives {

    static final String LIBRARY_NAME = "jgdt_renderdoc";

    private static final int TYPE_EMPTY = 0;
    private static final int TYPE_BOOL = 1;
    private static final int TYPE_INT32 = 2;
    private static final int TYPE_INT64 = 4;
    private static final int TYPE_FLOAT = 6;
    private static final int TYPE_DOUBLE = 7;

    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena SHARED_ARENA = Arena.ofAuto();
    private static final SymbolLookup LOOKUP = initLookup();

    private static final MethodHandle MH_ATTACH =
            downcall("jgdt_renderdoc_attach", FunctionDescriptor.of(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LOAD =
            downcall("jgdt_renderdoc_load_utf8", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_ENABLE_VULKAN =
            downcall("jgdt_renderdoc_enable_vulkan_implicit_layer", FunctionDescriptor.of(ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DEVICE_FROM_VK = downcall(
            "jgdt_renderdoc_device_pointer_from_vk_instance",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_GET_API_VERSION = downcall(
            "jgdt_renderdoc_get_api_version", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_SET_OPTION_U32 = downcall(
            "jgdt_renderdoc_set_capture_option_u32",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SET_OPTION_F32 = downcall(
            "jgdt_renderdoc_set_capture_option_f32",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT));
    private static final MethodHandle MH_GET_OPTION_U32 = downcall(
            "jgdt_renderdoc_get_capture_option_u32",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GET_OPTION_F32 = downcall(
            "jgdt_renderdoc_get_capture_option_f32",
            FunctionDescriptor.of(ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SET_FOCUS_KEYS = downcall(
            "jgdt_renderdoc_set_focus_toggle_keys",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_SET_CAPTURE_KEYS = downcall(
            "jgdt_renderdoc_set_capture_keys",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_GET_OVERLAY = downcall(
            "jgdt_renderdoc_get_overlay_bits", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MASK_OVERLAY = downcall(
            "jgdt_renderdoc_mask_overlay_bits",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_REMOVE_HOOKS =
            downcall("jgdt_renderdoc_remove_hooks", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_UNLOAD_CRASH =
            downcall("jgdt_renderdoc_unload_crash_handler", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SET_PATH_TEMPLATE = downcall(
            "jgdt_renderdoc_set_capture_file_path_template",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_GET_PATH_TEMPLATE = downcall(
            "jgdt_renderdoc_get_capture_file_path_template",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_GET_NUM_CAPTURES = downcall(
            "jgdt_renderdoc_get_num_captures", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_GET_CAPTURE = downcall(
            "jgdt_renderdoc_get_capture",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    private static final MethodHandle MH_SET_FILE_COMMENTS = downcall(
            "jgdt_renderdoc_set_capture_file_comments",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    private static final MethodHandle MH_IS_TARGET_CONNECTED = downcall(
            "jgdt_renderdoc_is_target_control_connected",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_LAUNCH_REPLAY = downcall(
            "jgdt_renderdoc_launch_replay_ui",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle MH_SHOW_REPLAY = downcall(
            "jgdt_renderdoc_show_replay_ui", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SET_ACTIVE_WINDOW = downcall(
            "jgdt_renderdoc_set_active_window",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_TRIGGER =
            downcall("jgdt_renderdoc_trigger_capture", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_TRIGGER_MULTI = downcall(
            "jgdt_renderdoc_trigger_multi_frame_capture",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_START_CAPTURE = downcall(
            "jgdt_renderdoc_start_frame_capture",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_IS_CAPTURING = downcall(
            "jgdt_renderdoc_is_frame_capturing", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_END_CAPTURE = downcall(
            "jgdt_renderdoc_end_frame_capture",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_DISCARD_CAPTURE = downcall(
            "jgdt_renderdoc_discard_frame_capture",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_SET_TITLE = downcall(
            "jgdt_renderdoc_set_capture_title", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_OBJ_ANN_STRING = downcall(
            "jgdt_renderdoc_set_object_annotation_string",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    private static final MethodHandle MH_OBJ_ANN_SCALAR = downcall(
            "jgdt_renderdoc_set_object_annotation_scalar",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_DOUBLE));
    private static final MethodHandle MH_GL_OBJ_ANN_STRING = downcall(
            "jgdt_renderdoc_set_gl_object_annotation_string",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    private static final MethodHandle MH_GL_OBJ_ANN_CLEAR = downcall(
            "jgdt_renderdoc_clear_gl_object_annotation",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS));
    private static final MethodHandle MH_CMD_ANN_STRING = downcall(
            "jgdt_renderdoc_set_command_annotation_string",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    private static final MethodHandle MH_CMD_ANN_SCALAR = downcall(
            "jgdt_renderdoc_set_command_annotation_scalar",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_DOUBLE));
    private static final MethodHandle MH_CMD_ANN_FLOAT_VEC = downcall(
            "jgdt_renderdoc_set_command_annotation_float_vec",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_CMD_ANN_INT_VEC = downcall(
            "jgdt_renderdoc_set_command_annotation_int_vec",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));

    private static final boolean FFM_ACTIVE = allResolved(
            MH_ATTACH,
            MH_LOAD,
            MH_ENABLE_VULKAN,
            MH_DEVICE_FROM_VK,
            MH_GET_API_VERSION,
            MH_SET_OPTION_U32,
            MH_SET_OPTION_F32,
            MH_GET_OPTION_U32,
            MH_GET_OPTION_F32,
            MH_SET_FOCUS_KEYS,
            MH_SET_CAPTURE_KEYS,
            MH_GET_OVERLAY,
            MH_MASK_OVERLAY,
            MH_REMOVE_HOOKS,
            MH_UNLOAD_CRASH,
            MH_SET_PATH_TEMPLATE,
            MH_GET_PATH_TEMPLATE,
            MH_GET_NUM_CAPTURES,
            MH_GET_CAPTURE,
            MH_SET_FILE_COMMENTS,
            MH_IS_TARGET_CONNECTED,
            MH_LAUNCH_REPLAY,
            MH_SHOW_REPLAY,
            MH_SET_ACTIVE_WINDOW,
            MH_TRIGGER,
            MH_TRIGGER_MULTI,
            MH_START_CAPTURE,
            MH_IS_CAPTURING,
            MH_END_CAPTURE,
            MH_DISCARD_CAPTURE,
            MH_SET_TITLE,
            MH_OBJ_ANN_STRING,
            MH_OBJ_ANN_SCALAR,
            MH_GL_OBJ_ANN_STRING,
            MH_GL_OBJ_ANN_CLEAR,
            MH_CMD_ANN_STRING,
            MH_CMD_ANN_SCALAR,
            MH_CMD_ANN_FLOAT_VEC,
            MH_CMD_ANN_INT_VEC);

    private RenderDocNatives() {}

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
            MemorySegment path = explicitPath != null ? arena.allocateFrom(explicitPath) : MemorySegment.NULL;
            return (long) MH_LOAD.invokeExact(path);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeEnableVulkanImplicitLayer() {
        try {
            return ((int) MH_ENABLE_VULKAN.invokeExact()) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeDevicePointerFromVkInstance(long vkInstance) {
        try {
            return (long) MH_DEVICE_FROM_VK.invokeExact(vkInstance);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeGetApiVersion(long handle, int[] outVersion3) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment buf = arena.allocate(ValueLayout.JAVA_INT, 3);
            MH_GET_API_VERSION.invokeExact(handle, buf);
            outVersion3[0] = buf.get(ValueLayout.JAVA_INT, 0);
            outVersion3[1] = buf.get(ValueLayout.JAVA_INT, 4);
            outVersion3[2] = buf.get(ValueLayout.JAVA_INT, 8);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeSetCaptureOptionU32(long handle, int option, int value) {
        try {
            return ((int) MH_SET_OPTION_U32.invokeExact(handle, option, value)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeSetCaptureOptionF32(long handle, int option, float value) {
        try {
            return ((int) MH_SET_OPTION_F32.invokeExact(handle, option, value)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeGetCaptureOptionU32(long handle, int option) {
        try {
            return (int) MH_GET_OPTION_U32.invokeExact(handle, option);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static float nativeGetCaptureOptionF32(long handle, int option) {
        try {
            return (float) MH_GET_OPTION_F32.invokeExact(handle, option);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetFocusToggleKeys(long handle, int[] keys) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment seg = keys != null && keys.length > 0
                    ? arena.allocateFrom(ValueLayout.JAVA_INT, keys)
                    : MemorySegment.NULL;
            MH_SET_FOCUS_KEYS.invokeExact(handle, seg, keys != null ? keys.length : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetCaptureKeys(long handle, int[] keys) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment seg = keys != null && keys.length > 0
                    ? arena.allocateFrom(ValueLayout.JAVA_INT, keys)
                    : MemorySegment.NULL;
            MH_SET_CAPTURE_KEYS.invokeExact(handle, seg, keys != null ? keys.length : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeGetOverlayBits(long handle) {
        try {
            return (int) MH_GET_OVERLAY.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMaskOverlayBits(long handle, int andMask, int orMask) {
        try {
            MH_MASK_OVERLAY.invokeExact(handle, andMask, orMask);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeRemoveHooks(long handle) {
        try {
            MH_REMOVE_HOOKS.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeUnloadCrashHandler(long handle) {
        try {
            MH_UNLOAD_CRASH.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetCaptureFilePathTemplate(long handle, String pathTemplate) {
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_PATH_TEMPLATE.invokeExact(handle, arena.allocateFrom(pathTemplate));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static String nativeGetCaptureFilePathTemplate(long handle) {
        try {
            MemorySegment ret = (MemorySegment) MH_GET_PATH_TEMPLATE.invokeExact(handle);
            if (ret == null || ret.address() == 0L) {
                return null;
            }
            return ret.reinterpret(Long.MAX_VALUE).getString(0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeGetNumCaptures(long handle) {
        try {
            return (int) MH_GET_NUM_CAPTURES.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static String nativeGetCapture(long handle, int index, long[] outTimestamp1) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment lenSeg = arena.allocate(ValueLayout.JAVA_INT, 1);
            MemorySegment tsSeg = arena.allocate(ValueLayout.JAVA_LONG, 1);
            if (((int) MH_GET_CAPTURE.invokeExact(handle, index, MemorySegment.NULL, lenSeg, tsSeg)) == 0) {
                return null;
            }
            int len = lenSeg.get(ValueLayout.JAVA_INT, 0);
            MemorySegment buf = arena.allocate(len + 1L);
            lenSeg.set(ValueLayout.JAVA_INT, 0, len);
            if (((int) MH_GET_CAPTURE.invokeExact(handle, index, buf, lenSeg, tsSeg)) == 0) {
                return null;
            }
            int actual = lenSeg.get(ValueLayout.JAVA_INT, 0);
            buf.set(ValueLayout.JAVA_BYTE, actual, (byte) 0);
            if (outTimestamp1 != null && outTimestamp1.length >= 1) {
                outTimestamp1[0] = tsSeg.get(ValueLayout.JAVA_LONG, 0);
            }
            return buf.getString(0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetCaptureFileComments(long handle, String filePath, String comments) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment path = filePath != null ? arena.allocateFrom(filePath) : MemorySegment.NULL;
            MemorySegment text = comments != null ? arena.allocateFrom(comments) : MemorySegment.NULL;
            MH_SET_FILE_COMMENTS.invokeExact(handle, path, text);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeIsTargetControlConnected(long handle) {
        try {
            return ((int) MH_IS_TARGET_CONNECTED.invokeExact(handle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeLaunchReplayUI(long handle, boolean connectTargetControl, String cmdline) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment cmd = cmdline != null ? arena.allocateFrom(cmdline) : MemorySegment.NULL;
            return (int) MH_LAUNCH_REPLAY.invokeExact(handle, connectTargetControl ? 1 : 0, cmd);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeShowReplayUI(long handle) {
        try {
            return ((int) MH_SHOW_REPLAY.invokeExact(handle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetActiveWindow(long handle, long device, long wndHandle) {
        try {
            MH_SET_ACTIVE_WINDOW.invokeExact(handle, device, wndHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeTriggerCapture(long handle) {
        try {
            MH_TRIGGER.invokeExact(handle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeTriggerMultiFrameCapture(long handle, int numFrames) {
        try {
            MH_TRIGGER_MULTI.invokeExact(handle, numFrames);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeStartFrameCapture(long handle, long device, long wndHandle) {
        try {
            MH_START_CAPTURE.invokeExact(handle, device, wndHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeIsFrameCapturing(long handle) {
        try {
            return ((int) MH_IS_CAPTURING.invokeExact(handle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeEndFrameCapture(long handle, long device, long wndHandle) {
        try {
            return ((int) MH_END_CAPTURE.invokeExact(handle, device, wndHandle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeDiscardFrameCapture(long handle, long device, long wndHandle) {
        try {
            return ((int) MH_DISCARD_CAPTURE.invokeExact(handle, device, wndHandle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeSetCaptureTitle(long handle, String title) {
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_TITLE.invokeExact(handle, arena.allocateFrom(title));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    private static int invokeObjectScalar(
            MethodHandle mh, long handle, long device, long objectPtr, String key, int type, long ival, double dval) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) mh.invokeExact(handle, device, objectPtr, arena.allocateFrom(key), type, ival, dval);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    private static int invokeCommandScalar(
            MethodHandle mh,
            long handle,
            long device,
            long queueOrCmdBuf,
            String key,
            int type,
            long ival,
            double dval) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) mh.invokeExact(handle, device, queueOrCmdBuf, arena.allocateFrom(key), type, ival, dval);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetObjectAnnotationString(long handle, long device, long objectPtr, String key, String value) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_OBJ_ANN_STRING.invokeExact(
                    handle, device, objectPtr, arena.allocateFrom(key), arena.allocateFrom(value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetObjectAnnotationBool(long handle, long device, long objectPtr, String key, boolean value) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_BOOL, value ? 1 : 0, 0.0);
    }

    static int nativeSetObjectAnnotationInt(long handle, long device, long objectPtr, String key, int value) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_INT32, value, 0.0);
    }

    static int nativeSetObjectAnnotationLong(long handle, long device, long objectPtr, String key, long value) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_INT64, value, 0.0);
    }

    static int nativeSetObjectAnnotationFloat(long handle, long device, long objectPtr, String key, float value) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_FLOAT, 0L, value);
    }

    static int nativeSetObjectAnnotationDouble(long handle, long device, long objectPtr, String key, double value) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_DOUBLE, 0L, value);
    }

    static int nativeClearObjectAnnotation(long handle, long device, long objectPtr, String key) {
        return invokeObjectScalar(MH_OBJ_ANN_SCALAR, handle, device, objectPtr, key, TYPE_EMPTY, 0L, 0.0);
    }

    static int nativeSetGLObjectAnnotationString(
            long handle, long device, int glIdentifier, int glName, String key, String value) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_GL_OBJ_ANN_STRING.invokeExact(
                    handle, device, glIdentifier, glName, arena.allocateFrom(key), arena.allocateFrom(value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeClearGLObjectAnnotation(long handle, long device, int glIdentifier, int glName, String key) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_GL_OBJ_ANN_CLEAR.invokeExact(handle, device, glIdentifier, glName, arena.allocateFrom(key));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetCommandAnnotationString(
            long handle, long device, long queueOrCmdBuf, String key, String value) {
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_CMD_ANN_STRING.invokeExact(
                    handle, device, queueOrCmdBuf, arena.allocateFrom(key), arena.allocateFrom(value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetCommandAnnotationBool(long handle, long device, long queueOrCmdBuf, String key, boolean value) {
        return invokeCommandScalar(
                MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_BOOL, value ? 1 : 0, 0.0);
    }

    static int nativeSetCommandAnnotationInt(long handle, long device, long queueOrCmdBuf, String key, int value) {
        return invokeCommandScalar(MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_INT32, value, 0.0);
    }

    static int nativeSetCommandAnnotationLong(long handle, long device, long queueOrCmdBuf, String key, long value) {
        return invokeCommandScalar(MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_INT64, value, 0.0);
    }

    static int nativeSetCommandAnnotationFloat(long handle, long device, long queueOrCmdBuf, String key, float value) {
        return invokeCommandScalar(MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_FLOAT, 0L, value);
    }

    static int nativeSetCommandAnnotationDouble(
            long handle, long device, long queueOrCmdBuf, String key, double value) {
        return invokeCommandScalar(MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_DOUBLE, 0L, value);
    }

    static int nativeSetCommandAnnotationFloatVec(
            long handle, long device, long queueOrCmdBuf, String key, float[] vec) {
        if (vec == null || vec.length < 1 || vec.length > 4) {
            return 3;
        }
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_CMD_ANN_FLOAT_VEC.invokeExact(
                    handle,
                    device,
                    queueOrCmdBuf,
                    arena.allocateFrom(key),
                    arena.allocateFrom(ValueLayout.JAVA_FLOAT, vec),
                    vec.length);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeSetCommandAnnotationIntVec(long handle, long device, long queueOrCmdBuf, String key, int[] vec) {
        if (vec == null || vec.length < 1 || vec.length > 4) {
            return 3;
        }
        Arena arena = SHARED_ARENA;
        try {
            return (int) MH_CMD_ANN_INT_VEC.invokeExact(
                    handle,
                    device,
                    queueOrCmdBuf,
                    arena.allocateFrom(key),
                    arena.allocateFrom(ValueLayout.JAVA_INT, vec),
                    vec.length);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeClearCommandAnnotation(long handle, long device, long queueOrCmdBuf, String key) {
        return invokeCommandScalar(MH_CMD_ANN_SCALAR, handle, device, queueOrCmdBuf, key, TYPE_EMPTY, 0L, 0.0);
    }
}
