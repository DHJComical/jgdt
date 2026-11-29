import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-nvtx")
description = "Zero-dependency Java 8+ bindings for NVIDIA NVTX3"

jgdtNative {
    zigModule.set("nvtx")
    libraryName.set("jgdt_nvtx")
    nativePackage.set("net.morphismmc.jgdt.nvtx")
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
        nativesClass = "NvtxNatives"
        postLoadProperty = "jgdt.nvtx.path"
        postLoadMethod = "nativeSetInjectionPath"

        fn("nativeSetInjectionPath") {
            c = "jgdt_nvtx_set_injection_path_utf8"
            // JNI on Windows forwards jchar units to the _utf16 entry point.
            cWindows = "jgdt_nvtx_set_injection_path_utf16"
            param("path", BindType.UTF8, windowsType = BindType.UTF16)
        }
        fn("nativeRangePush") {
            c = "jgdt_nvtx_range_push_utf8"
            returns = BindReturn.I32
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeRangePop") {
            c = "jgdt_nvtx_range_pop"
            returns = BindReturn.I32
        }
        fn("nativeRangeStart") {
            c = "jgdt_nvtx_range_start_utf8"
            returns = BindReturn.HANDLE
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeRangeEnd") {
            c = "jgdt_nvtx_range_end"
            param("rangeId", BindType.HANDLE)
        }
        fn("nativeMark") {
            c = "jgdt_nvtx_mark_utf8"
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeNameCategory") {
            c = "jgdt_nvtx_name_category_utf8"
            param("category", BindType.I32)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeNameCurrentThread") {
            c = "jgdt_nvtx_name_current_thread_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeDomainCreate") {
            c = "jgdt_nvtx_domain_create_utf8"
            returns = BindReturn.HANDLE
            param("name", BindType.UTF8)
        }
        fn("nativeDomainDestroy") {
            c = "jgdt_nvtx_domain_destroy"
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeDomainRegisterString") {
            c = "jgdt_nvtx_domain_register_string_utf8"
            returns = BindReturn.HANDLE
            param("domainHandle", BindType.HANDLE)
            param("str", BindType.UTF8)
        }
        fn("nativeDomainRangePush") {
            c = "jgdt_nvtx_domain_range_push_utf8"
            returns = BindReturn.I32
            param("domainHandle", BindType.HANDLE)
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeDomainRangePushRegistered") {
            c = "jgdt_nvtx_domain_range_push_reg"
            returns = BindReturn.I32
            param("domainHandle", BindType.HANDLE)
            param("strHandle", BindType.HANDLE)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeDomainRangePop") {
            c = "jgdt_nvtx_domain_range_pop"
            returns = BindReturn.I32
            param("domainHandle", BindType.HANDLE)
        }
        fn("nativeDomainRangeStart") {
            c = "jgdt_nvtx_domain_range_start_utf8"
            returns = BindReturn.HANDLE
            param("domainHandle", BindType.HANDLE)
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeDomainRangeEnd") {
            c = "jgdt_nvtx_domain_range_end"
            param("domainHandle", BindType.HANDLE)
            param("rangeId", BindType.HANDLE)
        }
        fn("nativeDomainMark") {
            c = "jgdt_nvtx_domain_mark_utf8"
            param("domainHandle", BindType.HANDLE)
            param("message", BindType.UTF8, nullable = true)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeDomainMarkRegistered") {
            c = "jgdt_nvtx_domain_mark_reg"
            param("domainHandle", BindType.HANDLE)
            param("strHandle", BindType.HANDLE)
            param("argbColor", BindType.I32)
            param("category", BindType.I32)
        }
        fn("nativeDomainNameCategory") {
            c = "jgdt_nvtx_domain_name_category_utf8"
            param("domainHandle", BindType.HANDLE)
            param("category", BindType.I32)
            param("name", BindType.UTF8, nullable = true)
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.nvtx")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
