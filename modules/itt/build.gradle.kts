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
