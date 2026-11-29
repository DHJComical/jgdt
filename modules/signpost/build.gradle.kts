import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-signpost")
description = "Zero-dependency Java 8+ bindings for Apple os_signpost (macOS Instruments)"

jgdtNative {
    zigModule.set("signpost")
    libraryName.set("jgdt_signpost")
    nativePackage.set("net.morphismmc.jgdt.signpost")
    targets.set(
        setOf(
            NativeTarget.MACOS_X86_64,
            NativeTarget.MACOS_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.EMBEDDED)
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.signpost")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(project(":modules:profiler"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
