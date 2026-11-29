package net.morphismmc.jgdt.buildlogic.services

import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import java.io.File
import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.zip.ZipInputStream

abstract class ZigToolchainService : BuildService<ZigToolchainService.Params> {

    interface Params : BuildServiceParameters {
        val zigVersion: Property<String>
        val gradleUserHome: DirectoryProperty
        val zigExecutableOverride: Property<String>
    }

    private data class ZigArchiveSpec(
        val url: String,
        val sha256: String,
        val isZip: Boolean,
        val exeName: String,
    )

    @Synchronized
    fun resolveZigExecutable(): File {
        val override = parameters.zigExecutableOverride.orNull?.trim().orEmpty()
        if (override.isNotEmpty()) {
            val file = File(override)
            if (!file.isFile) {
                throw GradleException("Configured Zig executable does not exist: $override")
            }
            return file
        }

        val version = parameters.zigVersion.get()
        val hostKey = detectHostKey()
        val spec = archiveSpecFor(version, hostKey)
        val cacheDir = parameters.gradleUserHome.get().asFile.toPath()
            .resolve("caches")
            .resolve("jgdt-zig")
            .resolve(version)
            .resolve(hostKey)

        val existing = findExecutableIn(cacheDir, spec.exeName)
        if (existing != null) {
            return existing.toFile()
        }

        Files.createDirectories(cacheDir.parent)
        val tmpWorkDir = Files.createTempDirectory(cacheDir.parent, "jgdt-zig-download-")
        try {
            val archiveExt = if (spec.isZip) ".zip" else ".tar.xz"
            val archiveFile = tmpWorkDir.resolve("zig-$version-$hostKey$archiveExt")
            downloadWithVerify(spec.url, spec.sha256, archiveFile)

            val extractDir = tmpWorkDir.resolve("extracted")
            Files.createDirectories(extractDir)
            if (spec.isZip) {
                extractZip(archiveFile, extractDir)
            } else {
                extractTarXz(archiveFile, extractDir)
            }

            val topDir = Files.list(extractDir).use { stream ->
                val entries = stream.toList()
                if (entries.size == 1 && Files.isDirectory(entries[0])) entries[0] else extractDir
            }

            if (findExecutableIn(cacheDir, spec.exeName) == null) {
                if (Files.exists(cacheDir)) {
                    cacheDir.toFile().deleteRecursively()
                }
                try {
                    Files.move(topDir, cacheDir, StandardCopyOption.REPLACE_EXISTING)
                } catch (e: Exception) {
                    if (findExecutableIn(cacheDir, spec.exeName) == null) {
                        throw GradleException("Failed to install Zig toolchain into $cacheDir", e)
                    }
                }
            }
        } finally {
            tmpWorkDir.toFile().deleteRecursively()
        }

        val resolved = findExecutableIn(cacheDir, spec.exeName)
            ?: throw GradleException("Zig executable '${spec.exeName}' not found under $cacheDir after extraction")
        resolved.toFile().setExecutable(true, false)
        return resolved.toFile()
    }

    private fun findExecutableIn(dir: Path, exeName: String): Path? {
        val direct = dir.resolve(exeName)
        if (Files.isRegularFile(direct)) {
            return direct
        }
        if (!Files.isDirectory(dir)) {
            return null
        }
        Files.list(dir).use { stream ->
            for (child in stream) {
                if (Files.isDirectory(child)) {
                    val nested = child.resolve(exeName)
                    if (Files.isRegularFile(nested)) {
                        return nested
                    }
                }
            }
        }
        return null
    }

    private fun downloadWithVerify(url: String, expectedSha256: String, target: Path) {
        var lastError: Exception? = null
        for (attempt in 1..3) {
            try {
                val connection = URI.create(url).toURL().openConnection()
                connection.connectTimeout = 30_000
                connection.readTimeout = 120_000
                connection.getInputStream().use { input ->
                    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING)
                }
                lastError = null
                break
            } catch (e: Exception) {
                lastError = e
                if (attempt < 3) {
                    Thread.sleep(2_000L * attempt)
                }
            }
        }
        if (lastError != null) {
            throw GradleException("Failed to download $url after 3 attempts", lastError)
        }
        val actual = sha256Hex(target)
        if (!actual.equals(expectedSha256, ignoreCase = true)) {
            throw GradleException(
                "SHA-256 mismatch for $url\n  expected: $expectedSha256\n  actual:   $actual"
            )
        }
    }

    private fun extractZip(zipFile: Path, destDir: Path) {
        val normalizedDest = destDir.toAbsolutePath().normalize()
        ZipInputStream(Files.newInputStream(zipFile).buffered()).use { zis ->
            val buffer = ByteArray(65_536)
            var entry = zis.nextEntry
            while (entry != null) {
                val outPath = normalizedDest.resolve(entry.name).normalize()
                if (!outPath.startsWith(normalizedDest)) {
                    throw GradleException("Unsafe zip entry path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    Files.createDirectories(outPath)
                } else {
                    Files.createDirectories(outPath.parent)
                    Files.newOutputStream(outPath).use { out ->
                        copyStream(zis, out, buffer)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun extractTarXz(archiveFile: Path, destDir: Path) {
        val process = ProcessBuilder("tar", "-xJf", archiveFile.toAbsolutePath().toString(), "-C", destDir.toAbsolutePath().toString())
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw GradleException("Failed to extract Zig archive via tar (exit $exitCode): $output")
        }
    }

    private fun copyStream(input: InputStream, output: java.io.OutputStream, buffer: ByteArray) {
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
        }
    }

    private fun sha256Hex(file: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(65_536)
        Files.newInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun detectHostKey(): String {
        val host = NativeTarget.currentHost()
            ?: throw GradleException(
                "Unsupported host for Zig toolchain: os.name=${System.getProperty("os.name")}, " +
                    "os.arch=${System.getProperty("os.arch")}"
            )
        return host.zigHostKey
    }

    private fun archiveSpecFor(version: String, hostKey: String): ZigArchiveSpec {
        if (version != "0.17.1") {
            throw GradleException(
                "No pinned Zig SHA-256 checksums configured for version '$version'. " +
                    "Add checksums in ZigToolchainService.kt or override via -Pjgdt.zigExecutable."
            )
        }
        val checksums = mapOf(
            "x86_64-windows" to "b03f477a1943673e02aca0f570e8030dffd536ce1f45cbc4d3326ec31159562e",
            "aarch64-windows" to "4789895bdb1e312a2ea73b2a7c0a0cc8d2ab62ba6976e834a7c54cf443377c15",
            "x86_64-linux" to "3581863e3cbcfd0fce0efc682ce7e9e93da96668a977791d356a26d2a7e9b17a",
            "aarch64-linux" to "a1546d5646eb184437918d6635ca6b762a0e889eac09cef720ee7a1ed3fe7795",
            "x86_64-macos" to "9af07b20319fbd0c92ee46ad23e81d6a782b1aaea2cfb8dcbff35f1d2c7ddbb7",
            "aarch64-macos" to "75f1bc7a1e9852f17ec9a0c1895f767c4ec56d46bc8a834920eece1d0359dd8d",
        )
        val sha = checksums[hostKey]
            ?: throw GradleException("Unsupported Zig host '$hostKey'")
        val isWindows = hostKey.endsWith("-windows")
        val ext = if (isWindows) "zip" else "tar.xz"
        return ZigArchiveSpec(
            url = "https://ziglang.org/download/$version/zig-$hostKey-$version.$ext",
            sha256 = sha,
            isZip = isWindows,
            exeName = if (isWindows) "zig.exe" else "zig",
        )
    }
}
