import net.morphismmc.jgdt.build.NativeLanguage
import net.morphismmc.jgdt.build.NativeTarget
import net.morphismmc.jgdt.build.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-itt")
description = "Zero-dependency Java 8+ bindings for Intel Instrumentation and Tracing Technology (ITT)"

jgdtNative {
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
    language.set(NativeLanguage.C)
    sources.from(
        files(
            "native/src/jgdt_itt.c",
            "native/third_party/ittapi/src/ittnotify/ittnotify_static.c",
        )
    )
    includeDirs.from(
        files(
            "native/third_party/ittapi/include",
            "native/third_party/ittapi/src/ittnotify",
        )
    )
    cFlags.addAll(
        "-Wno-unused-parameter",
        "-Wno-unused-function",
        "-Wno-sign-compare",
        "-Wno-missing-field-initializers",
    )
    linuxLdFlags.addAll("-ldl", "-lpthread")
    macosLdFlags.add("-lpthread")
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
