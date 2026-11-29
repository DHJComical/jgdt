import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-itt")
description = "Zero-dependency Java 8+ bindings for Intel Instrumentation and Tracing Technology (ITT)"

jgdtNative {
    zigModule.set("itt")
    libraryName.set("jgdt_itt")
    nativePackage.set("net.morphismmc.jgdt.itt")
    targets.set(
        setOf(
            NativeTarget.WINDOWS_X86_64,
            NativeTarget.WINDOWS_AARCH64,
            NativeTarget.LINUX_X86_64,
            NativeTarget.LINUX_AARCH64,
            NativeTarget.MACOS_X86_64,
            NativeTarget.MACOS_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.EMBEDDED)

    bindings {
        nativesClass = "IttNatives"
        postLoadProperty = "jgdt.itt.path"
        postLoadMethod = "nativeSetCollectorPath"

        fn("nativeSetCollectorPath") {
            c = "jgdt_itt_set_collector_path_utf8"
            param("path", BindType.UTF8)
        }
        fn("nativeDomainCreate") {
            c = "jgdt_itt_domain_create_utf8"
            returns = BindReturn.HANDLE
            param("name", BindType.UTF8)
        }
        fn("nativeDomainSetEnabled") {
            c = "jgdt_itt_domain_set_enabled"
            param("domainHandle", BindType.HANDLE)
            param("enabled", BindType.BOOL)
        }
        fn("nativeDomainIsEnabled") {
            c = "jgdt_itt_domain_is_enabled"
            returns = BindReturn.BOOL
            critical = true
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeStringHandleCreate") {
            c = "jgdt_itt_string_handle_create_utf8"
            returns = BindReturn.HANDLE
            param("value", BindType.UTF8)
        }
        fn("nativeTaskBegin") {
            c = "jgdt_itt_task_begin"
            param("domainHandle", BindType.HANDLE)
            param("stringHandle", BindType.HANDLE)
        }
        fn("nativeTaskEnd") {
            c = "jgdt_itt_task_end"
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeFrameBegin") {
            c = "jgdt_itt_frame_begin"
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeFrameEnd") {
            c = "jgdt_itt_frame_end"
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeMarker") {
            c = "jgdt_itt_marker"
            param("domainHandle", BindType.HANDLE)
            param("stringHandle", BindType.HANDLE)
            param("scope", BindType.I32)
        }
        fn("nativeCounterCreate") {
            c = "jgdt_itt_counter_create_utf8"
            returns = BindReturn.HANDLE
            param("name", BindType.UTF8)
            param("domainName", BindType.UTF8)
            param("metadataType", BindType.I32)
        }
        fn("nativeCounterSetLong") {
            c = "jgdt_itt_counter_set_long"
            param("counterHandle", BindType.HANDLE)
            param("type", BindType.I32)
            param("value", BindType.I64)
        }
        fn("nativeCounterSetDouble") {
            c = "jgdt_itt_counter_set_double"
            param("counterHandle", BindType.HANDLE)
            param("type", BindType.I32)
            param("value", BindType.F64)
        }
        fn("nativeCounterIncDelta") {
            c = "jgdt_itt_counter_inc_delta"
            param("counterHandle", BindType.HANDLE)
            param("delta", BindType.U64)
        }
        fn("nativeCounterDecDelta") {
            c = "jgdt_itt_counter_dec_delta"
            param("counterHandle", BindType.HANDLE)
            param("delta", BindType.U64)
        }
        fn("nativeCounterDestroy") {
            c = "jgdt_itt_counter_destroy"
            param("counterHandle", BindType.HANDLE)
        }
        fn("nativeThreadSetName") {
            c = "jgdt_itt_thread_set_name_utf8"
            param("name", BindType.UTF8)
        }
        fn("nativePause") {
            c = "jgdt_itt_pause"
        }
        fn("nativeResume") {
            c = "jgdt_itt_resume"
        }
        fn("nativeDetach") {
            c = "jgdt_itt_detach"
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.itt")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
