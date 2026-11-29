plugins {
    id("jgdt.java-library")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-jfr")
description = "Zero-dependency Java 8+ / 11+ Multi-Release JDK Flight Recorder (JFR) profiling bridge for jgdt"

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.jfr")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(project(":modules:profiler"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
