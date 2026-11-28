import java.util.*

plugins {
    application
    id("jgdt.spotless")
}

val osName = System.getProperty("os.name", "").lowercase(Locale.ROOT)
val lwjglNativesClassifier = when {
    osName.contains("win") -> "natives-windows"
    osName.contains("mac") || osName.contains("darwin") -> "natives-osx"
    else -> "natives-linux"
}

val lwjglNatives = configurations.create("lwjglNatives")

dependencies {
    implementation(project(":modules:renderdoc"))
    implementation(libs.lwjgl2)
    lwjglNatives("org.lwjgl.lwjgl:lwjgl-platform:${libs.versions.lwjgl2.get()}:$lwjglNativesClassifier")
}

tasks.named<JavaCompile>("compileJava") {
    options.release.set(8)
    options.encoding = "UTF-8"
}

val extractLwjglNatives = tasks.register<Sync>("extractLwjglNatives") {
    from(provider { lwjglNatives.files.map { zipTree(it) } })
    into(layout.buildDirectory.dir("lwjgl-natives"))
}

application {
    mainClass.set("net.morphismmc.jgdt.samples.lwjgl2.Lwjgl2RenderDocDemo")
}

val sampleJavaHome = providers.gradleProperty("jgdt.sampleJavaHome").orNull

tasks.named<JavaExec>("run") {
    dependsOn(extractLwjglNatives)
    val nativesDir = layout.buildDirectory.dir("lwjgl-natives")
    doFirst {
        jvmArgs("-Dorg.lwjgl.librarypath=${nativesDir.get().asFile.absolutePath}")
    }
    if (!sampleJavaHome.isNullOrBlank()) {
        val isWindows = System.getProperty("os.name", "").lowercase(Locale.ROOT).contains("win")
        val javaBin = File(sampleJavaHome, if (isWindows) "bin/java.exe" else "bin/java")
        setExecutable(javaBin.absolutePath)
    } else if (JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_24)) {
        jvmArgs("--enable-native-access=ALL-UNNAMED")
    }
}
