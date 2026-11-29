package net.morphismmc.jgdt.renderdoc;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NativeLoaderTest {

    @Test
    void extractToCacheWritesAndReusesHashMatchedFile(@TempDir Path tempDir) throws Exception {
        byte[] payload = "jgdt-native-binary-payload-v1".getBytes(StandardCharsets.UTF_8);

        Path first =
                NativeLoader.extractToCache(new ByteArrayInputStream(payload), "jgdt_test", "jgdt_test.dll", tempDir);
        assertTrue(Files.isRegularFile(first));
        assertArrayEquals(payload, Files.readAllBytes(first));
        assertTrue(first.getParent().getFileName().toString().startsWith("jgdt_test-"));

        FileTime sentinelTime = FileTime.fromMillis(System.currentTimeMillis() - 60_000L);
        Files.setLastModifiedTime(first, sentinelTime);

        Path second =
                NativeLoader.extractToCache(new ByteArrayInputStream(payload), "jgdt_test", "jgdt_test.dll", tempDir);
        assertEquals(first, second);
        // A rewrite would bump the mtime to ~now, so requiring it to stay at or
        // below the sentinel proves the hash-matched file was reused untouched.
        // Exact FileTime equality is too strict: JDK 8 ports (e.g. macOS) and
        // some filesystems only report second-precision mtimes, truncating the
        // sentinel on write or read.
        long secondMillis = Files.getLastModifiedTime(second).toMillis();
        assertTrue(
                secondMillis <= sentinelTime.toMillis(),
                "cached file should be reused untouched, but its mtime advanced: " + secondMillis);
    }

    @Test
    void extractToCacheOverwritesCorruptedExistingFile(@TempDir Path tempDir) throws Exception {
        byte[] payload = "valid-native-content".getBytes(StandardCharsets.UTF_8);

        Path target = NativeLoader.extractToCache(
                new ByteArrayInputStream(payload), "jgdt_corrupt", "libjgdt_corrupt.so", tempDir);
        Files.write(target, "corrupted".getBytes(StandardCharsets.UTF_8));

        Path repaired = NativeLoader.extractToCache(
                new ByteArrayInputStream(payload), "jgdt_corrupt", "libjgdt_corrupt.so", tempDir);
        assertEquals(target, repaired);
        assertArrayEquals(payload, Files.readAllBytes(repaired));
    }

    @Test
    void extractToCacheIsSafeUnderConcurrentContention(@TempDir Path tempDir) throws Exception {
        byte[] payload = "concurrent-native-binary-content".getBytes(StandardCharsets.UTF_8);
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);
        List<Future<Path>> futures = new ArrayList<Future<Path>>();

        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(new Callable<Path>() {
                    @Override
                    public Path call() throws Exception {
                        barrier.await();
                        return NativeLoader.extractToCache(
                                new ByteArrayInputStream(payload), "jgdt_race", "jgdt_race.dll", tempDir);
                    }
                }));
            }
            Path expected = null;
            for (Future<Path> future : futures) {
                Path p = future.get();
                if (expected == null) {
                    expected = p;
                } else {
                    assertEquals(expected, p);
                }
                assertArrayEquals(payload, Files.readAllBytes(p));
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void platformHelpersReturnConsistentNaming() {
        assertNotNull(NativeLoader.detectOs());
        assertNotNull(NativeLoader.detectArch());
        assertEquals("jgdt_renderdoc.dll", NativeLoader.mapLibraryFileName("jgdt_renderdoc", "windows"));
        assertEquals("libjgdt_renderdoc.so", NativeLoader.mapLibraryFileName("jgdt_renderdoc", "linux"));
        assertEquals("libjgdt_renderdoc.dylib", NativeLoader.mapLibraryFileName("jgdt_renderdoc", "macos"));
        assertEquals(
                "/META-INF/natives/linux-aarch64/libjgdt_renderdoc.so",
                NativeLoader.resourcePath("linux", "aarch64", "libjgdt_renderdoc.so"));
    }

    @Test
    void invalidJniPathOverrideDegradesGracefullyWithoutThrowing(@TempDir Path tempDir) {
        String key = "jgdt.jni.path";
        String previous = System.getProperty(key);
        Path missing = tempDir.resolve("does_not_exist_native_lib.bin");
        try {
            System.setProperty(key, missing.toString());
            NativeLoader.resetForTest("jgdt_fake_test_lib");
            assertFalse(NativeLoader.load("jgdt_fake_test_lib"));
            assertNotNull(NativeLoader.getLoadError("jgdt_fake_test_lib"));
        } finally {
            NativeLoader.resetForTest("jgdt_fake_test_lib");
            if (previous == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, previous);
            }
        }
    }

    @Test
    void symlinkJniPathOverrideIsAcceptedByResolveLibraryPath(@TempDir Path tempDir) throws Exception {
        Path target = tempDir.resolve("real_lib.bin");
        Files.write(target, "dummy-lib".getBytes(StandardCharsets.UTF_8));
        Path link = tempDir.resolve("link_lib.bin");
        try {
            Files.createSymbolicLink(link, target);
        } catch (UnsupportedOperationException | SecurityException | java.nio.file.FileSystemException e) {
            org.junit.jupiter.api.Assumptions.assumeTrue(
                    false, "Symbolic links not supported in this environment: " + e.getMessage());
            return;
        }

        String key = "jgdt.jni.path.jgdt_symlink_test";
        String previous = System.getProperty(key);
        try {
            System.setProperty(key, link.toString());
            NativeLoader.resetForTest("jgdt_symlink_test");
            Path resolved = NativeLoader.resolveLibraryPath("jgdt_symlink_test");
            assertNotNull(resolved, "Symlinked jgdt.jni.path override should resolve");
            assertEquals(link.toAbsolutePath(), resolved);
        } finally {
            NativeLoader.resetForTest("jgdt_symlink_test");
            if (previous == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, previous);
            }
        }
    }
}
