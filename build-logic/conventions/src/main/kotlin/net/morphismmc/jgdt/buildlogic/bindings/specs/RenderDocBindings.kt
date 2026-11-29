package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.ArrayElem
import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.BorrowedUtf8
import net.morphismmc.jgdt.buildlogic.bindings.CallMode
import net.morphismmc.jgdt.buildlogic.bindings.OwnedUtf8
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun renderdocBindingsSpec(): BindingsModel = bindingsSpec("RenderDocNatives") {
    fn("nativeAttach", "jgdt_renderdoc_attach") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadDefault", "jgdt_renderdoc_load_default") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadPath", "jgdt_renderdoc_load_path") {
        returns = ScalarReturn.HANDLE
        osPath("explicitPath")
    }
    fn("nativeEnableVulkanImplicitLayer", "jgdt_renderdoc_enable_vulkan_implicit_layer") {
        returns = ScalarReturn.BOOL
    }
    fn("nativeDevicePointerFromVkInstance", "jgdt_renderdoc_device_pointer_from_vk_instance") {
        returns = ScalarReturn.HANDLE
        callMode = CallMode.CRITICAL
        scalar("vkInstance", ScalarType.HANDLE)
    }
    fn("nativeGetApiVersion", "jgdt_renderdoc_get_api_version") {
        callMode = CallMode.CRITICAL_HEAP
        scalar("handle", ScalarType.HANDLE)
        outSpan("outVersion3", ArrayElem.I32, fixedLen = 3)
    }
    fn("nativeSetCaptureOptionU32", "jgdt_renderdoc_set_capture_option_u32") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
        scalar("option", ScalarType.I32)
        scalar("value", ScalarType.I32)
    }
    fn("nativeSetCaptureOptionF32", "jgdt_renderdoc_set_capture_option_f32") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
        scalar("option", ScalarType.I32)
        scalar("value", ScalarType.F32)
    }
    fn("nativeGetCaptureOptionU32", "jgdt_renderdoc_get_capture_option_u32") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("option", ScalarType.I32)
    }
    fn("nativeGetCaptureOptionF32", "jgdt_renderdoc_get_capture_option_f32") {
        returns = ScalarReturn.F32
        scalar("handle", ScalarType.HANDLE)
        scalar("option", ScalarType.I32)
    }
    fn("nativeSetFocusToggleKeys", "jgdt_renderdoc_set_focus_toggle_keys") {
        scalar("handle", ScalarType.HANDLE)
        inSpan("keys", ArrayElem.I32, countArg = true, nullable = true)
    }
    fn("nativeSetCaptureKeys", "jgdt_renderdoc_set_capture_keys") {
        scalar("handle", ScalarType.HANDLE)
        inSpan("keys", ArrayElem.I32, countArg = true, nullable = true)
    }
    fn("nativeGetOverlayBits", "jgdt_renderdoc_get_overlay_bits") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeMaskOverlayBits", "jgdt_renderdoc_mask_overlay_bits") {
        scalar("handle", ScalarType.HANDLE)
        scalar("andMask", ScalarType.I32)
        scalar("orMask", ScalarType.I32)
    }
    fn("nativeRemoveHooks", "jgdt_renderdoc_remove_hooks") {
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeUnloadCrashHandler", "jgdt_renderdoc_unload_crash_handler") {
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeSetCaptureFilePathTemplate", "jgdt_renderdoc_set_capture_file_path_template") {
        scalar("handle", ScalarType.HANDLE)
        utf8("pathTemplate", nullable = true)
    }
    fn("nativeGetCaptureFilePathTemplate", "jgdt_renderdoc_get_capture_file_path_template") {
        returns = BorrowedUtf8
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeGetNumCaptures", "jgdt_renderdoc_get_num_captures") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeGetCapture", "jgdt_renderdoc_get_capture_alloc") {
        returns = OwnedUtf8("jgdt_renderdoc_free_string")
        scalar("handle", ScalarType.HANDLE)
        scalar("index", ScalarType.I32)
        outSpan("outTimestamp1", ArrayElem.U64, fixedLen = 1, nullable = true)
    }
    fn("nativeSetCaptureFileComments", "jgdt_renderdoc_set_capture_file_comments") {
        scalar("handle", ScalarType.HANDLE)
        utf8("filePath", nullable = true)
        utf8("comments", nullable = true)
    }
    fn("nativeIsTargetControlConnected", "jgdt_renderdoc_is_target_control_connected") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeLaunchReplayUI", "jgdt_renderdoc_launch_replay_ui") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("connectTargetControl", ScalarType.BOOL)
        utf8("cmdline", nullable = true)
    }
    fn("nativeShowReplayUI", "jgdt_renderdoc_show_replay_ui") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeSetActiveWindow", "jgdt_renderdoc_set_active_window") {
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("wndHandle", ScalarType.HANDLE)
    }
    fn("nativeTriggerCapture", "jgdt_renderdoc_trigger_capture") {
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeTriggerMultiFrameCapture", "jgdt_renderdoc_trigger_multi_frame_capture") {
        scalar("handle", ScalarType.HANDLE)
        scalar("numFrames", ScalarType.I32)
    }
    fn("nativeStartFrameCapture", "jgdt_renderdoc_start_frame_capture") {
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("wndHandle", ScalarType.HANDLE)
    }
    fn("nativeIsFrameCapturing", "jgdt_renderdoc_is_frame_capturing") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeEndFrameCapture", "jgdt_renderdoc_end_frame_capture") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("wndHandle", ScalarType.HANDLE)
    }
    fn("nativeDiscardFrameCapture", "jgdt_renderdoc_discard_frame_capture") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("wndHandle", ScalarType.HANDLE)
    }
    fn("nativeSetCaptureTitle", "jgdt_renderdoc_set_capture_title") {
        scalar("handle", ScalarType.HANDLE)
        utf8("title", nullable = true)
    }
    fn("nativeSetObjectAnnotationString", "jgdt_renderdoc_set_object_annotation_string") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("objectPtr", ScalarType.HANDLE)
        utf8("key", nullable = true)
        utf8("value", nullable = true)
    }
    fn("nativeSetObjectAnnotationScalar", "jgdt_renderdoc_set_object_annotation_scalar") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("objectPtr", ScalarType.HANDLE)
        utf8("key", nullable = true)
        scalar("type", ScalarType.I32)
        scalar("ival", ScalarType.I64)
        scalar("dval", ScalarType.F64)
    }
    fn("nativeSetGLObjectAnnotationString", "jgdt_renderdoc_set_gl_object_annotation_string") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("glIdentifier", ScalarType.U32)
        scalar("glName", ScalarType.U32)
        utf8("key", nullable = true)
        utf8("value", nullable = true)
    }
    fn("nativeClearGLObjectAnnotation", "jgdt_renderdoc_clear_gl_object_annotation") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("glIdentifier", ScalarType.U32)
        scalar("glName", ScalarType.U32)
        utf8("key", nullable = true)
    }
    fn("nativeSetCommandAnnotationString", "jgdt_renderdoc_set_command_annotation_string") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("queueOrCmdBuf", ScalarType.HANDLE)
        utf8("key", nullable = true)
        utf8("value", nullable = true)
    }
    fn("nativeSetCommandAnnotationScalar", "jgdt_renderdoc_set_command_annotation_scalar") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("queueOrCmdBuf", ScalarType.HANDLE)
        utf8("key", nullable = true)
        scalar("type", ScalarType.I32)
        scalar("ival", ScalarType.I64)
        scalar("dval", ScalarType.F64)
    }
    fn("nativeSetCommandAnnotationFloatVec", "jgdt_renderdoc_set_command_annotation_float_vec") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("queueOrCmdBuf", ScalarType.HANDLE)
        utf8("key", nullable = true)
        inSpan("vec", ArrayElem.F32, countArg = true, nullable = true)
    }
    fn("nativeSetCommandAnnotationIntVec", "jgdt_renderdoc_set_command_annotation_int_vec") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("device", ScalarType.HANDLE)
        scalar("queueOrCmdBuf", ScalarType.HANDLE)
        utf8("key", nullable = true)
        inSpan("vec", ArrayElem.I32, countArg = true, nullable = true)
    }
}
