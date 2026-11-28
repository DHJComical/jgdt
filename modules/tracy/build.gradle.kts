import net.morphismmc.jgdt.build.NativeLanguage
import net.morphismmc.jgdt.build.NativeTarget
import net.morphismmc.jgdt.build.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-tracy")
description = "Zero-dependency Java 8+ bindings for the Tracy Profiler"

jgdtNative {
    libraryName.set("jgdt_tracy")
    nativePackage.set("net.morphismmc.jgdt.tracy")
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
    packagingMode.set(PackagingMode.CLASSIFIER)
    language.set(NativeLanguage.CPP)
    sources.from(
        files(
            "native/src/jgdt_tracy.cpp",
            "native/src/jgdt_tracy_client.cpp",
        )
    )
    includeDirs.from(files("native/third_party/tracy"))
    cFlags.addAll(
        "-DTRACY_ENABLE",
        "-DTRACY_ON_DEMAND",
        "-DTRACY_FIBERS",
        "-DTRACY_NO_CALLSTACK",
        "-DTRACY_NO_SYSTEM_TRACING",
        "-Wno-unused-parameter",
        "-Wno-missing-field-initializers",
    )
    windowsLdFlags.addAll("-lws2_32", "-ldbghelp", "-ladvapi32", "-luser32", "-lole32", "-lsecur32")
    linuxLdFlags.addAll("-lpthread", "-ldl")
    macosLdFlags.add("-lpthread")
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.tracy")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
