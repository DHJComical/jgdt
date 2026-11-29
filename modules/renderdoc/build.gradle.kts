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
