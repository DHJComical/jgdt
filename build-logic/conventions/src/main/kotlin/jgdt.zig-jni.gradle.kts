import net.morphismmc.jgdt.build.GenerateNativeLoaderTask
import net.morphismmc.jgdt.build.JgdtNativeExtension
import net.morphismmc.jgdt.build.NativeTarget
import net.morphismmc.jgdt.build.OsFamily
import net.morphismmc.jgdt.build.PackagingMode
import net.morphismmc.jgdt.build.ZigCompileTask
import net.morphismmc.jgdt.build.ZigToolchainService
import org.gradle.jvm.tasks.Jar

plugins {
    id("jgdt.java-library")
}

val jgdtNative = extensions.create<JgdtNativeExtension>("jgdtNative")

val libsCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
val pinnedZigVersion = libsCatalog.findVersion("zig").get().requiredVersion
val zigExecutableProp = providers.gradleProperty("jgdt.zigExecutable")
    .orElse(providers.environmentVariable("JGDT_ZIG_EXECUTABLE"))

val zigToolchainService = gradle.sharedServices.registerIfAbsent("jgdtZigToolchain", ZigToolchainService::class.java) {
    parameters.zigVersion.set(pinnedZigVersion)
    parameters.gradleUserHome.set(gradle.gradleUserHomeDir)
    parameters.zigExecutableOverride.set(zigExecutableProp)
}

val generateNativeLoader = tasks.register<GenerateNativeLoaderTask>("generateNativeLoader") {
    templateFile.set(rootProject.layout.projectDirectory.file("shared-native-loader/src/main/java/NativeLoader.java.template"))
    targetPackage.set(jgdtNative.nativePackage)
    outputDir.set(layout.buildDirectory.dir("generated/sources/native-loader/java/main"))
}

extensions.getByType<SourceSetContainer>().named("main") {
    java.srcDir(generateNativeLoader.flatMap { it.outputDir })
}

afterEvaluate {
    val allTargets = providers.gradleProperty("jgdt.allTargets")
        .map { it.toBoolean() }
        .orElse(false)
        .get()
    val targetsFilter = providers.gradleProperty("jgdt.targets")
        .orNull
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.toSet()

    val configuredTargets = jgdtNative.targets.get()
    val hostTarget = NativeTarget.currentHost()
    val activeTargets = when {
        targetsFilter != null -> configuredTargets.filter { targetsFilter.contains(it.classifier) }
        allTargets -> configuredTargets.toList()
        hostTarget != null && configuredTargets.contains(hostTarget) -> listOf(hostTarget)
        else -> emptyList()
    }

    if (activeTargets.isEmpty()) {
        logger.lifecycle(
            "[jgdt] No active native targets for ${project.path} (host=$hostTarget, configured=$configuredTargets, allTargets=$allTargets)"
        )
    }

    val compileJavaTask = tasks.named<JavaCompile>("compileJava")
    val javaHome = System.getProperty("java.home")
    val jdkInclude = File(javaHome, "include").let { direct ->
        if (direct.isDirectory) direct else File(File(javaHome).parentFile, "include")
    }

    val compileTasks = activeTargets.map { target ->
        val taskName = "compileNative${target.taskNameSuffix()}"
        val osCFlags = when (target.osFamily) {
            OsFamily.WINDOWS -> jgdtNative.windowsCFlags
            OsFamily.LINUX -> jgdtNative.linuxCFlags
            OsFamily.MACOS -> jgdtNative.macosCFlags
        }
        val osLdFlags = when (target.osFamily) {
            OsFamily.WINDOWS -> jgdtNative.windowsLdFlags
            OsFamily.LINUX -> jgdtNative.linuxLdFlags
            OsFamily.MACOS -> jgdtNative.macosLdFlags
        }
        tasks.register<ZigCompileTask>(taskName) {
            dependsOn(compileJavaTask)
            usesService(zigToolchainService)
            this.zigService.set(zigToolchainService)
            this.zigVersion.set(pinnedZigVersion)
            this.zigExecutableOverride.set(zigExecutableProp)
            this.target.set(target)
            this.libraryBaseName.set(jgdtNative.libraryName)
            this.language.set(jgdtNative.language)
            this.extraCFlags.set(jgdtNative.cFlags.zip(osCFlags) { base, osSpecific -> base + osSpecific })
            this.extraLdFlags.set(osLdFlags)
            this.sourceFiles.from(jgdtNative.sources)
            this.includeDirs.from(jgdtNative.includeDirs)
            this.jniHeadersDir.set(compileJavaTask.flatMap { it.options.headerOutputDirectory })
            this.jdkIncludeDir.set(jdkInclude)
            this.jniMdDir.set(layout.buildDirectory.dir("tmp/jgdt-jni-md"))
            this.zigGlobalCacheDir.set(File(gradle.gradleUserHomeDir, "caches/jgdt-zig-build-cache"))
            this.zigLocalCacheDir.set(layout.buildDirectory.dir("tmp/zig-local-cache/${target.classifier}"))
            this.outputRootDir.set(layout.buildDirectory.dir("natives/${target.classifier}"))
        }
    }

    tasks.register("compileNatives") {
        group = "build"
        description = "Compiles JNI native libraries for active targets."
        dependsOn(compileTasks)
    }

    if (!allTargets) {
        plugins.withId("maven-publish") {
            val warning = "[jgdt] ${project.path} is being published without -Pjgdt.allTargets=true: " +
                "artifacts will embed only the host native. For full releases use -Pjgdt.allTargets=true."
            listOf("publish", "publishToMavenLocal").forEach { publishTask ->
                tasks.named(publishTask) {
                    doFirst { logger.warn(warning) }
                }
            }
        }
    }

    when (jgdtNative.packagingMode.get()) {
        PackagingMode.EMBEDDED -> {
            tasks.named<ProcessResources>("processResources") {
                for (compileTask in compileTasks) {
                    from(compileTask.flatMap { it.outputRootDir })
                }
            }
        }

        PackagingMode.CLASSIFIER -> {
            val hostNativeRuntime = configurations.create("hostNativeRuntime") {
                isCanBeConsumed = true
                isCanBeResolved = false
            }
            if (hostTarget != null) {
                val hostTask = compileTasks.find { it.name == "compileNative${hostTarget.taskNameSuffix()}" }
                if (hostTask != null) {
                    tasks.named<ProcessResources>("processTestResources") {
                        from(hostTask.flatMap { it.outputRootDir })
                    }
                }
            }
            val nativeJars = activeTargets.zip(compileTasks).map { (target, compileTask) ->
                val jarTask = tasks.register<Jar>("jarNatives${target.taskNameSuffix()}") {
                    group = "build"
                    description = "Packages native binaries for ${target.classifier}."
                    archiveClassifier.set("natives-${target.classifier}")
                    from(compileTask.flatMap { it.outputRootDir })
                }
                if (target == hostTarget) {
                    artifacts.add(hostNativeRuntime.name, jarTask)
                }
                jarTask
            }
            tasks.named("assemble") {
                dependsOn(nativeJars)
            }
            plugins.withId("maven-publish") {
                extensions.configure<PublishingExtension> {
                    publications.withType<MavenPublication>().configureEach {
                        for (nativeJar in nativeJars) {
                            artifact(nativeJar)
                        }
                    }
                }
            }
        }
    }
}
