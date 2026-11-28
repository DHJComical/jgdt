import net.morphismmc.jgdt.build.NativeLanguage
import net.morphismmc.jgdt.build.NativeTarget
import net.morphismmc.jgdt.build.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-pix")
description = "Zero-dependency Java 8+ bindings for Microsoft WinPixEventRuntime (PIX)"

jgdtNative {
    libraryName.set("jgdt_pix")
    nativePackage.set("net.morphismmc.jgdt.pix")
    targets.set(
        setOf(
            NativeTarget.WINDOWS_X86_64,
            NativeTarget.WINDOWS_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.EMBEDDED)
    language.set(NativeLanguage.C)
    sources.from(fileTree("native/src") { include("*.c") })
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
