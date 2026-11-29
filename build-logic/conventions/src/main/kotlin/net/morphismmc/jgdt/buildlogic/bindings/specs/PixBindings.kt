package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun pixBindingsSpec(): BindingsModel = bindingsSpec("PixNatives") {
    headerDoc = """
        Plain-C ABI for jgdt_pix: consumed by the Java 25+ Panama FFM fast path
        and by the thin JNI shell in jgdt_pix_jni.c. No JNI types appear here.

        PIX's capture and counter APIs take wchar_t strings on Windows, so the ABI
        exposes UTF-16 (uint16_t) / OS-path entry points to avoid lossy ANSI
        transcoding while keeping JNI and FFM marshalling identical.
    """.trimIndent()

    fn("nativeAttach", "jgdt_pix_attach") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadDefault", "jgdt_pix_load_default") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadPath", "jgdt_pix_load_path") {
        returns = ScalarReturn.HANDLE
        osPath("explicitPath")
    }
    fn("nativeLoadCapturer", "jgdt_pix_load_capturer") {
        returns = ScalarReturn.BOOL
        scalar("gpuCapturer", ScalarType.BOOL)
    }
    fn("nativeBeginEvent", "jgdt_pix_begin_event_utf8") {
        scalar("handle", ScalarType.HANDLE)
        scalar("color", ScalarType.U64)
        utf8("name")
    }
    fn("nativeEndEvent", "jgdt_pix_end_event") {
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeSetMarker", "jgdt_pix_set_marker_utf8") {
        scalar("handle", ScalarType.HANDLE)
        scalar("color", ScalarType.U64)
        utf8("name")
    }
    fn("nativeReportCounter", "jgdt_pix_report_counter_utf16") {
        scalar("handle", ScalarType.HANDLE)
        utf16("name")
        scalar("value", ScalarType.F32)
    }
    fn("nativeBeginCapture", "jgdt_pix_begin_capture") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("flags", ScalarType.I32)
        osPath("fileName", nullable = true)
    }
    fn("nativeEndCapture", "jgdt_pix_end_capture") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("discard", ScalarType.BOOL)
    }
    fn("nativeGetCaptureState", "jgdt_pix_get_capture_state") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeGpuCaptureNextFrames", "jgdt_pix_gpu_capture_next_frames") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        osPath("fileName", nullable = true)
        scalar("numFrames", ScalarType.I32)
    }
    fn("nativeSetTargetWindow", "jgdt_pix_set_target_window") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("hwnd", ScalarType.U64)
    }
}
