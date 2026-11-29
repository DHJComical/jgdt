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
