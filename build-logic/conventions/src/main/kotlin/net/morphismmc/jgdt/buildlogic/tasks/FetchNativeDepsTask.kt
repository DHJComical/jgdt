package net.morphismmc.jgdt.buildlogic.tasks

import net.morphismmc.jgdt.buildlogic.services.ZigToolchainService
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.nio.file.Files
import javax.inject.Inject

/**
 * Serializes the upstream dependency download for a single module:
 * `zig build -Dmodule=<name> -Dfetch_only=true` runs the configure pass, which
 * demands exactly the lazy package that module needs and lets the build
 * runner fetch it. Compile tasks depend on this so parallel builds never race
 * on the same network fetch.
 *
 * Note: `zig build --fetch=needed` is intentionally NOT used here — in Zig
 * 0.17 it only resolves eagerly-declared packages and never observes which
 * lazy dependencies the configure pass demands, so it would fetch nothing.
 *
 * With [fetchAll] enabled the task instead runs `zig build --fetch=all`,
 * pulling every lazy dependency declared in build.zig.zon (CI pre-warm /
 * offline preparation).
 */
abstract class FetchNativeDepsTask : DefaultTask() {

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
    abstract val fetchAll: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val zigModule: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildZonFile: RegularFileProperty

    @get:Internal
    abstract val zigGlobalCacheDir: DirectoryProperty

    @get:Internal
    abstract val zigLocalCacheDir: DirectoryProperty

    @get:Internal
    abstract val zigPkgDir: DirectoryProperty

    @TaskAction
    fun fetch() {
        val globalCache = zigGlobalCacheDir.get().asFile.toPath()
        val localCache = zigLocalCacheDir.get().asFile.toPath()
        val pkgDir = zigPkgDir.get().asFile.toPath()
        Files.createDirectories(globalCache)
        Files.createDirectories(localCache)
        Files.createDirectories(pkgDir)

        val zigExe = zigService.get().resolveZigExecutable()

        val args = mutableListOf(
            "build",
            "--build-file", buildFile.get().asFile.absolutePath,
        )
        if (fetchAll.get()) {
            args.add("--fetch=all")
        } else {
            args.add("-Dmodule=${zigModule.get()}")
            args.add("-Dfetch_only=true")
        }

        execOps.exec {
            executable = zigExe.absolutePath
            this.args = args
            environment("ZIG_GLOBAL_CACHE_DIR", globalCache.toAbsolutePath().toString())
            environment("ZIG_LOCAL_CACHE_DIR", localCache.toAbsolutePath().toString())
            environment("ZIG_LOCAL_PKG_DIR", pkgDir.toAbsolutePath().toString())
        }
    }
}
