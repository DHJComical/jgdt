import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.bindings.InArr
import net.morphismmc.jgdt.buildlogic.bindings.OnInvalid
import net.morphismmc.jgdt.buildlogic.bindings.OutArr
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-renderdoc")
description = "Zero-dependency Java 8+ bindings for the RenderDoc in-application API"

jgdtNative {
    zigModule.set("renderdoc")
    libraryName.set("jgdt_renderdoc")
    nativePackage.set("net.morphismmc.jgdt.renderdoc")
    targets.set(
        setOf(
            NativeTarget.WINDOWS_X86_64,
            NativeTarget.WINDOWS_AARCH64,
            NativeTarget.LINUX_X86_64,
            NativeTarget.LINUX_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.EMBEDDED)

    bindings {
        nativesClass = "RenderDocNatives"
        // renderdoc_app.h uses bool in C mode (stdbool.h); the eRENDERDOC_* enum
        // constants feed the annotation cArgs; malloc/free serve nativeGetCapture.
        jniPrelude = """
            #include <stdbool.h>
            #include <stdlib.h>

            #include "renderdoc_app.h"
        """.trimIndent()
        // Java-side annotation type codes mirroring the eRENDERDOC_* enum.
        ffmPrelude = """
            private static final int TYPE_EMPTY = 0;
            private static final int TYPE_BOOL = 1;
            private static final int TYPE_INT32 = 2;
            private static final int TYPE_INT64 = 4;
            private static final int TYPE_FLOAT = 6;
            private static final int TYPE_DOUBLE = 7;
        """.trimIndent()

        fn("nativeAttach") {
            c = "jgdt_renderdoc_attach"
            returns = BindReturn.HANDLE
        }
        fn("nativeLoad") {
            c = "jgdt_renderdoc_load_utf8"
            cWindows = "jgdt_renderdoc_load_utf16"
            returns = BindReturn.HANDLE
            param("explicitPath", BindType.UTF8, nullable = true, windowsType = BindType.UTF16, oomReturn = "0")
        }
        fn("nativeEnableVulkanImplicitLayer") {
            c = "jgdt_renderdoc_enable_vulkan_implicit_layer"
            returns = BindReturn.BOOL
        }
        fn("nativeDevicePointerFromVkInstance") {
            c = "jgdt_renderdoc_device_pointer_from_vk_instance"
            returns = BindReturn.HANDLE
            param("vkInstance", BindType.HANDLE)
        }
        fn("nativeGetApiVersion") {
            c = "jgdt_renderdoc_get_api_version"
            param("handle", BindType.HANDLE)
            param("outVersion3", BindType.I32_ARR, marshal = OutArr(3))
        }
        fn("nativeSetCaptureOptionU32") {
            c = "jgdt_renderdoc_set_capture_option_u32"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
            param("option", BindType.I32)
            param("value", BindType.I32)
        }
        fn("nativeSetCaptureOptionF32") {
            c = "jgdt_renderdoc_set_capture_option_f32"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
            param("option", BindType.I32)
            param("value", BindType.F32)
        }
        fn("nativeGetCaptureOptionU32") {
            c = "jgdt_renderdoc_get_capture_option_u32"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("option", BindType.I32)
        }
        fn("nativeGetCaptureOptionF32") {
            c = "jgdt_renderdoc_get_capture_option_f32"
            returns = BindReturn.F32
            param("handle", BindType.HANDLE)
            param("option", BindType.I32)
        }
        fn("nativeSetFocusToggleKeys") {
            c = "jgdt_renderdoc_set_focus_toggle_keys"
            param("handle", BindType.HANDLE)
            // Null/empty array still reaches the core as (NULL, 0) — it resets the keys.
            param("keys", BindType.I32_ARR, marshal = InArr(countArg = true, onInvalid = OnInvalid.CALL_NULL))
        }
        fn("nativeSetCaptureKeys") {
            c = "jgdt_renderdoc_set_capture_keys"
            param("handle", BindType.HANDLE)
            param("keys", BindType.I32_ARR, marshal = InArr(countArg = true, onInvalid = OnInvalid.CALL_NULL))
        }
        fn("nativeGetOverlayBits") {
            c = "jgdt_renderdoc_get_overlay_bits"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
        }
        fn("nativeMaskOverlayBits") {
            c = "jgdt_renderdoc_mask_overlay_bits"
            param("handle", BindType.HANDLE)
            param("andMask", BindType.I32)
            param("orMask", BindType.I32)
        }
        fn("nativeRemoveHooks") {
            c = "jgdt_renderdoc_remove_hooks"
            param("handle", BindType.HANDLE)
        }
        fn("nativeUnloadCrashHandler") {
            c = "jgdt_renderdoc_unload_crash_handler"
            param("handle", BindType.HANDLE)
        }
        fn("nativeSetCaptureFilePathTemplate") {
            c = "jgdt_renderdoc_set_capture_file_path_template"
            param("handle", BindType.HANDLE)
            param("pathTemplate", BindType.UTF8, nullable = true)
        }
        fn("nativeGetCaptureFilePathTemplate") {
            c = "jgdt_renderdoc_get_capture_file_path_template"
            returns = BindReturn.UTF8
            param("handle", BindType.HANDLE)
        }
        fn("nativeGetNumCaptures") {
            c = "jgdt_renderdoc_get_num_captures"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
        }
        fn("nativeGetCapture") {
            c = "jgdt_renderdoc_get_capture"
            returns = BindReturn.UTF8
            ffmReturn = BindReturn.I32
            ffmSig = listOf(BindType.HANDLE, BindType.I32, BindType.U8_ARR, BindType.I32_ARR, BindType.U64_ARR)
            param("handle", BindType.HANDLE)
            param("index", BindType.I32)
            param("outTimestamp1", BindType.U64_ARR, nullable = true)
            jniBody = """
                if (index < 0) {
                    return NULL;
                }
                uint32_t path_len = 0;
                uint64_t timestamp = 0;
                if (jgdt_renderdoc_get_capture((uint64_t)handle, (uint32_t)index, NULL, &path_len, &timestamp) == 0) {
                    return NULL;
                }
                size_t cap = (size_t)path_len + 1;
                char *buf = (char *)malloc(cap);
                if (buf == NULL) {
                    return NULL;
                }
                buf[0] = '\0';
                int32_t cap_ok = jgdt_renderdoc_get_capture((uint64_t)handle, (uint32_t)index, buf, &path_len, &timestamp);
                /* A second capture inserted concurrently could grow path_len
                 * past the allocation; clamp before writing the terminator. */
                buf[path_len < cap ? path_len : cap - 1] = '\0';
                jstring result = NULL;
                if (cap_ok != 0) {
                    if (outTimestamp1 != NULL && (*env)->GetArrayLength(env, outTimestamp1) >= 1) {
                        jlong ts = (jlong)timestamp;
                        (*env)->SetLongArrayRegion(env, outTimestamp1, 0, 1, &ts);
                    }
                    result = (*env)->NewStringUTF(env, buf);
                }
                free(buf);
                return result;
            """.trimIndent()
            ffmBody = """
                try (Arena arena = Arena.ofConfined()) {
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
            """.trimIndent()
        }
        fn("nativeSetCaptureFileComments") {
            c = "jgdt_renderdoc_set_capture_file_comments"
            param("handle", BindType.HANDLE)
            param("filePath", BindType.UTF8, nullable = true)
            param("comments", BindType.UTF8, nullable = true)
        }
        fn("nativeIsTargetControlConnected") {
            c = "jgdt_renderdoc_is_target_control_connected"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
        }
        fn("nativeLaunchReplayUI") {
            c = "jgdt_renderdoc_launch_replay_ui"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("connectTargetControl", BindType.BOOL)
            param("cmdline", BindType.UTF8, nullable = true)
        }
        fn("nativeShowReplayUI") {
            c = "jgdt_renderdoc_show_replay_ui"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
        }
        fn("nativeSetActiveWindow") {
            c = "jgdt_renderdoc_set_active_window"
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("wndHandle", BindType.HANDLE)
        }
        fn("nativeTriggerCapture") {
            c = "jgdt_renderdoc_trigger_capture"
            param("handle", BindType.HANDLE)
        }
        fn("nativeTriggerMultiFrameCapture") {
            c = "jgdt_renderdoc_trigger_multi_frame_capture"
            param("handle", BindType.HANDLE)
            param("numFrames", BindType.I32)
        }
        fn("nativeStartFrameCapture") {
            c = "jgdt_renderdoc_start_frame_capture"
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("wndHandle", BindType.HANDLE)
        }
        fn("nativeIsFrameCapturing") {
            c = "jgdt_renderdoc_is_frame_capturing"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
        }
        fn("nativeEndFrameCapture") {
            c = "jgdt_renderdoc_end_frame_capture"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("wndHandle", BindType.HANDLE)
        }
        fn("nativeDiscardFrameCapture") {
            c = "jgdt_renderdoc_discard_frame_capture"
            returns = BindReturn.BOOL
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("wndHandle", BindType.HANDLE)
        }
        fn("nativeSetCaptureTitle") {
            c = "jgdt_renderdoc_set_capture_title"
            param("handle", BindType.HANDLE)
            param("title", BindType.UTF8, nullable = true)
        }
        fn("nativeSetObjectAnnotationString") {
            c = "jgdt_renderdoc_set_object_annotation_string"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.UTF8)
        }
        fn("nativeSetObjectAnnotationBool") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.BOOL)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Bool", "(int64_t)(value != 0 ? 1 : 0)", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_BOOL", "value ? 1L : 0L", "0.0",
            )
        }
        fn("nativeSetObjectAnnotationInt") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.I32)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Int32", "(int64_t)value", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_INT32", "(long) value", "0.0",
            )
        }
        fn("nativeSetObjectAnnotationLong") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.I64)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Int64", "(int64_t)value", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_INT64", "value", "0.0",
            )
        }
        fn("nativeSetObjectAnnotationFloat") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.F32)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Float", "0", "(double)value",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_FLOAT", "0L", "(double) value",
            )
        }
        fn("nativeSetObjectAnnotationDouble") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.F64)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Double", "0", "(double)value",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_DOUBLE", "0L", "value",
            )
        }
        fn("nativeClearObjectAnnotation") {
            c = "jgdt_renderdoc_set_object_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("objectPtr", BindType.HANDLE)
            param("key", BindType.UTF8)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)objectPtr", "key_utf",
                "(int32_t)eRENDERDOC_Empty", "0", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "objectPtr", "arena.allocateFrom(key)",
                "TYPE_EMPTY", "0L", "0.0",
            )
        }
        fn("nativeSetGLObjectAnnotationString") {
            c = "jgdt_renderdoc_set_gl_object_annotation_string"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("glIdentifier", BindType.I32)
            param("glName", BindType.I32)
            param("key", BindType.UTF8)
            param("value", BindType.UTF8)
        }
        fn("nativeClearGLObjectAnnotation") {
            c = "jgdt_renderdoc_clear_gl_object_annotation"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("glIdentifier", BindType.I32)
            param("glName", BindType.I32)
            param("key", BindType.UTF8)
        }
        fn("nativeSetCommandAnnotationString") {
            c = "jgdt_renderdoc_set_command_annotation_string"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.UTF8)
        }
        fn("nativeSetCommandAnnotationBool") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.BOOL)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Bool", "(int64_t)(value != 0 ? 1 : 0)", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_BOOL", "value ? 1L : 0L", "0.0",
            )
        }
        fn("nativeSetCommandAnnotationInt") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.I32)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Int32", "(int64_t)value", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_INT32", "(long) value", "0.0",
            )
        }
        fn("nativeSetCommandAnnotationLong") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.I64)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Int64", "(int64_t)value", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_INT64", "value", "0.0",
            )
        }
        fn("nativeSetCommandAnnotationFloat") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.F32)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Float", "0", "(double)value",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_FLOAT", "0L", "(double) value",
            )
        }
        fn("nativeSetCommandAnnotationDouble") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("value", BindType.F64)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Double", "0", "(double)value",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_DOUBLE", "0L", "value",
            )
        }
        fn("nativeSetCommandAnnotationFloatVec") {
            c = "jgdt_renderdoc_set_command_annotation_float_vec"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("vec", BindType.F32_ARR, marshal = InArr(countArg = true, minLen = "1", maxLen = 4, invalidReturn = "3"))
        }
        fn("nativeSetCommandAnnotationIntVec") {
            c = "jgdt_renderdoc_set_command_annotation_int_vec"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            param("vec", BindType.I32_ARR, marshal = InArr(countArg = true, minLen = "1", maxLen = 4, invalidReturn = "3"))
        }
        fn("nativeClearCommandAnnotation") {
            c = "jgdt_renderdoc_set_command_annotation_scalar"
            returns = BindReturn.I32
            nullCheckReturn = "3"
            callOnOom = true
            param("handle", BindType.HANDLE)
            param("device", BindType.HANDLE)
            param("queueOrCmdBuf", BindType.HANDLE)
            param("key", BindType.UTF8)
            cArgs = listOf(
                "(uint64_t)handle", "(uint64_t)device", "(uint64_t)queueOrCmdBuf", "key_utf",
                "(int32_t)eRENDERDOC_Empty", "0", "0.0",
            )
            ffmSig = listOf(
                BindType.HANDLE, BindType.HANDLE, BindType.HANDLE,
                BindType.UTF8, BindType.I32, BindType.I64, BindType.F64,
            )
            ffmArgs = listOf(
                "handle", "device", "queueOrCmdBuf", "arena.allocateFrom(key)",
                "TYPE_EMPTY", "0L", "0.0",
            )
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.renderdoc")
    }
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
