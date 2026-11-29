plugins {
    id("jgdt.java-library")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-profiler")
description = "Optional zero-transitive-dependency profiler aggregator and JVM telemetry monitor for jgdt"

dependencies {
    testImplementation(project(":modules:tracy"))
    testImplementation(project(":modules:nvtx"))
    testImplementation(project(":modules:itt"))
    testImplementation(project(":modules:pix"))
    testImplementation(project(":modules:signpost"))
    testImplementation(project(":modules:jfr"))
    testRuntimeOnly(project(path = ":modules:tracy", configuration = "hostNativeRuntime"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.profiler")
    }
}
