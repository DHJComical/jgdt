package net.morphismmc.jgdt.buildlogic

import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode
import net.morphismmc.jgdt.buildlogic.services.ZigToolchainService
import net.morphismmc.jgdt.buildlogic.tasks.FetchNativeDepsTask
import net.morphismmc.jgdt.buildlogic.tasks.GenerateBindingsTask
import net.morphismmc.jgdt.buildlogic.tasks.GenerateNativeLoaderTask
import net.morphismmc.jgdt.buildlogic.tasks.ZigCompileTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources
import java.io.File

class JgdtZigJniPlugin : Plugin<Project> {

    companion object {
        const val GENERATED_JAVA25_DIR_PROP = "jgdt.generatedJava25Dir"
        const val GENERATED_JAVA25_DIR_REL = "generated/sources/jgdt-bindings/java25/main"
        const val GENERATED_JAVA_MAIN_DIR_REL = "generated/sources/jgdt-bindings/java/main"
        const val GENERATED_JNI_C_DIR_REL = "generated/sources/jgdt-bindings/jni-c"
    }

    override fun apply(project: Project) {
        // Signal for JgdtJavaLibraryPlugin: the jgdt.bindings generator emits
        // FFM sources into this build dir, so compileJava25 must exist even
        // when the module has no handwritten src/main/java25 directory.
        project.extensions.extraProperties.set(
            GENERATED_JAVA25_DIR_PROP, GENERATED_JAVA25_DIR_REL,
        )
        project.pluginManager.apply(JgdtJavaLibraryPlugin::class.java)

        val jgdtNative = project.extensions.create("jgdtNative", JgdtNativeExtension::class.java)

        val libsCatalog = project.extensions.getByType(VersionCatalogsExtension::class.java).named("libs")
        val pinnedZigVersion = libsCatalog.findVersion("zig").get().requiredVersion
        val zigExecutableProp = project.providers.gradleProperty("jgdt.zigExecutable")
            .orElse(project.providers.environmentVariable("JGDT_ZIG_EXECUTABLE"))

        val zigToolchainService = project.gradle.sharedServices.registerIfAbsent(
            "jgdtZigToolchain",
            ZigToolchainService::class.java,
        ) {
            parameters.zigVersion.set(pinnedZigVersion)
            parameters.gradleUserHome.set(project.gradle.gradleUserHomeDir)
            parameters.zigExecutableOverride.set(zigExecutableProp)
        }

        val generateNativeLoader = project.tasks.register("generateNativeLoader", GenerateNativeLoaderTask::class.java) {
            templateFile.set(
                project.rootProject.layout.projectDirectory.file("shared-native-loader/src/main/java/NativeLoader.java.template")
            )
            targetPackage.set(jgdtNative.nativePackage)
            outputDir.set(project.layout.buildDirectory.dir("generated/sources/native-loader/java/main"))
        }

        project.extensions.getByType(SourceSetContainer::class.java).named("main") {
            java.srcDir(generateNativeLoader.flatMap { it.outputDir })
        }

        // The openjavaformat spotlessJava* tasks walk every java srcDir eagerly;
        // they must run after the generated source dirs actually exist.
        project.tasks.matching { it.name.startsWith("spotless") }.configureEach {
            dependsOn(generateNativeLoader)
        }

        project.afterEvaluate {
            configureNatives(project, jgdtNative, zigToolchainService, pinnedZigVersion, zigExecutableProp)
        }
    }

    private fun configureNatives(
        project: Project,
        jgdtNative: JgdtNativeExtension,
        zigToolchainService: Provider<ZigToolchainService>,
        pinnedZigVersion: String,
        zigExecutableProp: Provider<String>,
    ) {
        val allTargets = project.providers.gradleProperty("jgdt.allTargets")
            .map { it.toBoolean() }
            .orElse(false)
            .get()
        val targetsFilter = project.providers.gradleProperty("jgdt.targets")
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
            project.logger.lifecycle(
                "[jgdt] No active native targets for ${project.path} (host=$hostTarget, configured=$configuredTargets, allTargets=$allTargets)"
            )
        }

        val compileJavaTask = project.tasks.named("compileJava", JavaCompile::class.java)
        val javaHome = project.providers.systemProperty("java.home").get()
        val jdkInclude = File(javaHome, "include").let { direct ->
            if (direct.isDirectory) direct else File(File(javaHome).parentFile, "include")
        }

        val nativeBuildDir = project.rootProject.layout.projectDirectory.dir("native")
        val zigGlobalCache = File(project.gradle.gradleUserHomeDir, "caches/jgdt-zig-build-cache")
        val zigPkgDir = File(project.gradle.gradleUserHomeDir, "caches/jgdt-zig-pkg")

        val fetchNativeDeps = project.tasks.register("fetchNativeDeps", FetchNativeDepsTask::class.java) {
            usesService(zigToolchainService)
            zigService.set(zigToolchainService)
            zigVersion.set(pinnedZigVersion)
            zigExecutableOverride.set(zigExecutableProp)
            fetchAll.set(false)
            zigModule.set(jgdtNative.zigModule)
            buildFile.set(nativeBuildDir.file("build.zig"))
            buildZonFile.set(nativeBuildDir.file("build.zig.zon"))
            jdkIncludeDir.set(jdkInclude.absolutePath)
            zigGlobalCacheDir.set(zigGlobalCache)
            zigLocalCacheDir.set(project.layout.buildDirectory.dir("tmp/zig-local-cache-fetch"))
            this.zigPkgDir.set(zigPkgDir)
        }

        // Single-shot pre-warm for CI / offline prep: pulls every lazy dep in
        // build.zig.zon with one zig invocation. Registered once on the root
        // project since all module plugins share the same fetch target.
        if (project.rootProject.tasks.findByName("fetchAllNativeDeps") == null) {
            project.rootProject.tasks.register("fetchAllNativeDeps", FetchNativeDepsTask::class.java) {
                group = "build"
                description = "Fetches every lazy Zig package dependency (zig build --fetch=all)."
                usesService(zigToolchainService)
                zigService.set(zigToolchainService)
                zigVersion.set(pinnedZigVersion)
                zigExecutableOverride.set(zigExecutableProp)
                fetchAll.set(true)
                buildFile.set(nativeBuildDir.file("build.zig"))
                buildZonFile.set(nativeBuildDir.file("build.zig.zon"))
                jdkIncludeDir.set(jdkInclude.absolutePath)
                zigGlobalCacheDir.set(zigGlobalCache)
                zigLocalCacheDir.set(project.rootProject.layout.buildDirectory.dir("tmp/zig-local-cache-fetch-all"))
                this.zigPkgDir.set(zigPkgDir)
            }
        }

        val bindingsModel = jgdtNative.bindings
            .takeIf { it.functions.isNotEmpty() }
            ?.toModel()
        val generateBindings = bindingsModel?.let { model ->
            project.tasks.register("generateBindings", GenerateBindingsTask::class.java) {
                spec.set(model)
                nativePackage.set(jgdtNative.nativePackage)
                libraryName.set(jgdtNative.libraryName)
                zigModule.set(jgdtNative.zigModule)
                javaMainDir.set(project.layout.buildDirectory.dir(GENERATED_JAVA_MAIN_DIR_REL))
                java25Dir.set(project.layout.buildDirectory.dir(GENERATED_JAVA25_DIR_REL))
                jniCDir.set(project.layout.buildDirectory.dir(GENERATED_JNI_C_DIR_REL))
            }
        }
        if (generateBindings != null) {
            project.extensions.getByType(SourceSetContainer::class.java).named("main") {
                java.srcDir(generateBindings.flatMap { it.javaMainDir })
            }
            // Same eager-srcDir problem as generateNativeLoader (see apply()).
            project.tasks.matching { it.name.startsWith("spotless") }.configureEach {
                dependsOn(generateBindings)
            }
            project.tasks.named("compileJava", JavaCompile::class.java) {
                dependsOn(generateBindings)
            }
            project.tasks.matching { t -> t.name == "compileJava25" }.configureEach {
                (this as JavaCompile).source(generateBindings.flatMap { b -> b.java25Dir })
                dependsOn(generateBindings)
            }
        }

        val compileTasks = activeTargets.map { target ->
            val taskName = "compileNative${target.taskNameSuffix()}"
            project.tasks.register(taskName, ZigCompileTask::class.java) {
                dependsOn(compileJavaTask)
                dependsOn(fetchNativeDeps)
                if (generateBindings != null) {
                    dependsOn(generateBindings)
                    extraSources.from(generateBindings.flatMap { it.jniCDir })
                }
                usesService(zigToolchainService)
                zigService.set(zigToolchainService)
                zigVersion.set(pinnedZigVersion)
                zigExecutableOverride.set(zigExecutableProp)
                this.target.set(target)
                zigModule.set(jgdtNative.zigModule)
                libraryBaseName.set(jgdtNative.libraryName)
                buildFile.set(nativeBuildDir.file("build.zig"))
                buildZonFile.set(nativeBuildDir.file("build.zig.zon"))
                nativeSourceDir.set(project.layout.projectDirectory.dir("native"))
                jniHeadersDir.set(compileJavaTask.flatMap { it.options.headerOutputDirectory })
                jdkIncludeDir.set(jdkInclude)
                jniMdDir.set(project.layout.buildDirectory.dir("tmp/jgdt-jni-md"))
                zigGlobalCacheDir.set(zigGlobalCache)
                zigLocalCacheDir.set(project.layout.buildDirectory.dir("tmp/zig-local-cache/${target.classifier}"))
                this.zigPkgDir.set(zigPkgDir)
                outputRootDir.set(project.layout.buildDirectory.dir("natives/${target.classifier}"))
            }
        }

        project.tasks.register("compileNatives") {
            group = "build"
            description = "Compiles JNI native libraries for active targets."
            dependsOn(compileTasks)
        }

        if (!allTargets) {
            project.pluginManager.withPlugin("maven-publish") {
                val message = "[jgdt] ${project.path} is being published without -Pjgdt.allTargets=true: " +
                    "artifacts will embed only the host native."
                val allowPartial = project.providers.gradleProperty("jgdt.allowPartialPublish")
                    .map { it.toBoolean() }
                    .orElse(false)
                    .get()
                project.tasks.named("publishToMavenLocal") {
                    doFirst { logger.warn("$message For full releases use -Pjgdt.allTargets=true.") }
                }
                if (!allowPartial) {
                    project.tasks.named("publish") {
                        doFirst {
                            throw GradleException(
                                "$message Refusing remote publish. Use -Pjgdt.allTargets=true " +
                                    "or -Pjgdt.allowPartialPublish=true to publish anyway."
                            )
                        }
                    }
                }
            }
        }

        when (jgdtNative.packagingMode.get()) {
            PackagingMode.EMBEDDED -> {
                project.tasks.named("processResources", ProcessResources::class.java) {
                    for (compileTask in compileTasks) {
                        from(compileTask.flatMap { it.outputRootDir })
                    }
                    filesMatching("META-INF/licenses/**") {
                        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
                    }
                }
            }

            PackagingMode.CLASSIFIER -> configureClassifierPackaging(project, hostTarget, activeTargets, compileTasks)
        }
    }

    private fun configureClassifierPackaging(
        project: Project,
        hostTarget: NativeTarget?,
        activeTargets: List<NativeTarget>,
        compileTasks: List<TaskProvider<ZigCompileTask>>,
    ) {
        val hostNativeRuntime = project.configurations.create("hostNativeRuntime")
        hostNativeRuntime.isCanBeConsumed = true
        hostNativeRuntime.isCanBeResolved = false

        if (hostTarget != null) {
            val hostTask = compileTasks.find { it.name == "compileNative${hostTarget.taskNameSuffix()}" }
            if (hostTask != null) {
                project.tasks.named("processTestResources", ProcessResources::class.java) {
                    from(hostTask.flatMap { it.outputRootDir })
                }
            }
        }

        val nativeJars = activeTargets.zip(compileTasks).map { (target, compileTask) ->
            val jarTask = project.tasks.register("jarNatives${target.taskNameSuffix()}", Jar::class.java) {
                group = "build"
                description = "Packages native binaries for ${target.classifier}."
                archiveClassifier.set("natives-${target.classifier}")
                from(compileTask.flatMap { it.outputRootDir })
            }
            if (target == hostTarget) {
                project.artifacts.add(hostNativeRuntime.name, jarTask)
            }
            jarTask
        }

        project.tasks.named("assemble") {
            dependsOn(nativeJars)
        }

        project.pluginManager.withPlugin("maven-publish") {
            project.extensions.configure(PublishingExtension::class.java) {
                publications.withType(MavenPublication::class.java).configureEach {
                    for (nativeJar in nativeJars) {
                        artifact(nativeJar)
                    }
                }
            }
        }
    }
}
