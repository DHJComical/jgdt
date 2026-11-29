import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-aftermath")
description = "Zero-dependency Java 8+ bindings for NVIDIA Nsight Aftermath GPU crash dumps"

jgdtNative {
    zigModule.set("aftermath")
    libraryName.set("jgdt_aftermath")
    nativePackage.set("net.morphismmc.jgdt.aftermath")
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
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.aftermath")
    }
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

val localAftermathSdkDir = rootProject.file(".local-sdks/aftermath")
if (localAftermathSdkDir.isDirectory && System.getProperty("jgdt.aftermath.path") == null) {
    val sdkPath = localAftermathSdkDir.absolutePath
    tasks.named<Test>("test") {
        systemProperty("jgdt.aftermath.path", sdkPath)
    }
}
