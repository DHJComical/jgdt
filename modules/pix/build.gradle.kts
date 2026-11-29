import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-pix")
description = "Zero-dependency Java 8+ bindings for Microsoft WinPixEventRuntime (PIX)"

jgdtNative {
    zigModule.set("pix")
    libraryName.set("jgdt_pix")
    nativePackage.set("net.morphismmc.jgdt.pix")
    targets.set(
        setOf(
            NativeTarget.WINDOWS_X86_64,
            NativeTarget.WINDOWS_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.EMBEDDED)

    bindings {
        nativesClass = "PixNatives"
        // HRESULT fallback for non-Windows compilations of the JNI shell.
        jniPrelude = """
            #ifndef E_OUTOFMEMORY
            #define E_OUTOFMEMORY ((int32_t)0x8007000E)
            #endif
        """.trimIndent()

        fn("nativeAttach") {
            c = "jgdt_pix_attach"
            returns = BindReturn.HANDLE
        }
        fn("nativeLoad") {
            c = "jgdt_pix_load_utf16"
            returns = BindReturn.HANDLE
            // The core distinguishes NULL (probe + default bind) from an empty
            // string (probe only, never default bind). Marshal failure means the
            // path existed but could not be copied: probe only via attach().
            param("explicitPath", BindType.UTF16, nullable = true, oomReturn = "jgdt_pix_attach()")
        }
        fn("nativeLoadCapturer") {
            c = "jgdt_pix_load_capturer"
            returns = BindReturn.BOOL
            param("gpuCapturer", BindType.BOOL)
        }
        fn("nativeBeginEvent") {
            c = "jgdt_pix_begin_event_utf8"
            param("handle", BindType.HANDLE)
            param("color", BindType.U64)
            param("name", BindType.UTF8)
        }
        fn("nativeEndEvent") {
            c = "jgdt_pix_end_event"
            param("handle", BindType.HANDLE)
        }
        fn("nativeSetMarker") {
            c = "jgdt_pix_set_marker_utf8"
            param("handle", BindType.HANDLE)
            param("color", BindType.U64)
            param("name", BindType.UTF8)
        }
        fn("nativeReportCounter") {
            c = "jgdt_pix_report_counter_utf16"
            param("handle", BindType.HANDLE)
            param("name", BindType.UTF16)
            param("value", BindType.F32)
        }
        fn("nativeBeginCapture") {
            c = "jgdt_pix_begin_capture_utf16"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("flags", BindType.I32)
            param("fileName", BindType.UTF16, nullable = true, oomReturn = "E_OUTOFMEMORY")
        }
        fn("nativeEndCapture") {
            c = "jgdt_pix_end_capture"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("discard", BindType.BOOL)
        }
        fn("nativeGetCaptureState") {
            c = "jgdt_pix_get_capture_state"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
        }
        fn("nativeGpuCaptureNextFrames") {
            c = "jgdt_pix_gpu_capture_next_frames_utf16"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("fileName", BindType.UTF16, nullable = true, oomReturn = "E_OUTOFMEMORY")
            param("numFrames", BindType.I32)
        }
        fn("nativeSetTargetWindow") {
            c = "jgdt_pix_set_target_window"
            returns = BindReturn.I32
            param("handle", BindType.HANDLE)
            param("hwnd", BindType.U64)
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.pix")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
