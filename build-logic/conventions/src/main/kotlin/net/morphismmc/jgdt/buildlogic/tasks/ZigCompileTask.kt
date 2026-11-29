package net.morphismmc.jgdt.buildlogic.tasks

import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.services.ZigToolchainService
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import javax.inject.Inject

/**
 * Invokes `zig build` with the shared native/build.zig to cross-compile one
 * jgdt native module for a single target. Upstream dependencies are resolved
 * lazily through native/build.zig.zon by the Zig package manager.
 */
@CacheableTask
abstract class ZigCompileTask : DefaultTask() {

    @get:Inject
    abstract val execOps: ExecOperations

    @get:Internal
    abstract val zigService: Property<ZigToolchainService>

    @get:Input
    abstract val zigVersion: Property<String>

    @get:Input
    @get:Optional
    abstract val zigExecutableOverride: Property<String>

    @get:Input
    abstract val target: Property<NativeTarget>

    /** Module key dispatched via -Dmodule= (e.g. tracy, itt, nvtx, pix, renderdoc). */
    @get:Input
    abstract val zigModule: Property<String>

    @get:Input
    abstract val libraryBaseName: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildZonFile: RegularFileProperty

    /** The module's native/ directory (src + vendored includes); tracked for UP-TO-DATE checks. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val nativeSourceDir: DirectoryProperty

    /** Generated C/C++ sources outside native/ (e.g. jgdt_<mod>_jni.c from GenerateBindingsTask). */
    @get:InputFiles
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val extraSources: org.gradle.api.file.ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val jniHeadersDir: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val jdkIncludeDir: DirectoryProperty

    @get:Internal
    abstract val jniMdDir: DirectoryProperty

    @get:Internal
    abstract val zigGlobalCacheDir: DirectoryProperty

    @get:Internal
    abstract val zigLocalCacheDir: DirectoryProperty

    /** Zig local package directory holding extracted upstream sources (ZIG_LOCAL_PKG_DIR). */
    @get:Internal
    abstract val zigPkgDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputRootDir: DirectoryProperty

    @TaskAction
    fun compile() {
        val nativeTarget = target.get()

        val outRoot = outputRootDir.get().asFile
        outRoot.deleteRecursively()

        val mdDir = jniMdDir.get().asFile.toPath()
        Files.createDirectories(mdDir)
        mdDir.resolve("jni_md.h").toFile().writeText(CROSS_PLATFORM_JNI_MD_H, StandardCharsets.UTF_8)

        val globalCache = zigGlobalCacheDir.get().asFile.toPath()
        val localCache = zigLocalCacheDir.get().asFile.toPath()
        val pkgDir = zigPkgDir.get().asFile.toPath()
        Files.createDirectories(globalCache)
        Files.createDirectories(localCache)
        Files.createDirectories(pkgDir)

        val zigExe = zigService.get().resolveZigExecutable()

        execOps.exec {
            executable = zigExe.absolutePath
            args = listOf(
                "build",
                "--build-file", buildFile.get().asFile.absolutePath,
                "--prefix", outRoot.absolutePath,
                "-Dmodule=${zigModule.get()}",
                "-Dtarget=${nativeTarget.zigTriple}",
                "-Doptimize=ReleaseFast",
                "-Dlibname=${libraryBaseName.get()}",
                "-Djdk_include=${jdkIncludeDir.get().asFile.absolutePath}",
                "-Djni_md=${mdDir.toAbsolutePath()}",
                "-Djni_headers=${jniHeadersDir.get().asFile.absolutePath}",
                "-Dinstall_subdir=META-INF/natives/${nativeTarget.classifier}",
            )
            environment("ZIG_GLOBAL_CACHE_DIR", globalCache.toAbsolutePath().toString())
            environment("ZIG_LOCAL_CACHE_DIR", localCache.toAbsolutePath().toString())
            environment("ZIG_LOCAL_PKG_DIR", pkgDir.toAbsolutePath().toString())
        }
    }

    companion object {
        private val CROSS_PLATFORM_JNI_MD_H: String by lazy {
            requireNotNull(ZigCompileTask::class.java.getResource("jni_md.h")) {
                "jni_md.h missing from build-logic classpath"
            }.readText(StandardCharsets.UTF_8)
        }
    }
}
