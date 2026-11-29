package net.morphismmc.jgdt.tracy;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class TracyTest {

    @Test
    void nativeLibraryLoadsAndActivatesFfmOnJava25Plus() {
        assertTrue(Tracy.isAvailable(), "jgdt_tracy native library should load");
        assertTrue(Tracy.getTime() >= 0L);

        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        if (javaFeature >= 25) {
            assertTrue(Tracy.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
        }

        SourceLocation loc1 = Tracy.sourceLocation("RenderFrame", "render", "Renderer.java", 42, 0x33AAFF);
        SourceLocation loc2 = Tracy.sourceLocation("RenderFrame", "render", "Renderer.java", 42, 0x33AAFF);
        assertTrue(loc1.isValid());
        assertSame(loc1, loc2, "Identical source locations must be cached and reused");
    }

    @Test
    void handlesPlotsPoolsFrameImagesSharedLocksExecutorAndJvmMonitor() throws Exception {
        Tracy.setThreadName("jgdt-tracy-main");
        Tracy.appInfo("jgdt-tracy full suite");

        TracyPlot plot = Tracy.createPlot("FrameTimeMs", PlotFormat.NUMBER, false, true, 0x22CC88);
        assertTrue(plot.isAvailable());
        assertEquals("FrameTimeMs", plot.getName());
        plot.set(16.6);
        plot.set(16.6f);
        plot.set(17L);

        TracyMemoryPool pool = Tracy.createMemoryPool("DirectStaging");
        assertTrue(pool.isAvailable());
        pool.alloc(0x10000L, 4096L);
        pool.free(0x10000L);
        pool.discard();

        TracyFrameMark namedFrame = Tracy.createFrameMark("RenderLoop");
        assertTrue(namedFrame.isAvailable());
        namedFrame.mark();
        try (AutoCloseable ignored = namedFrame.scope()) {
            long token = Tracy.zoneBeginRaw(Tracy.sourceLocation("RawZone"));
            Tracy.zoneEndRaw(token);
        }

        byte[] rgbaBytes = new byte[16 * 16 * 4];
        Tracy.frameImage(rgbaBytes, 16, 16, 0, false);
        ByteBuffer rgbaBuf = ByteBuffer.allocateDirect(8 * 8 * 4);
        Tracy.frameImage(rgbaBuf, 8, 8, 0, true);
        assertThrows(IllegalArgumentException.class, () -> Tracy.frameImage(new byte[6 * 6 * 4], 6, 6, 0, false));

        for (MessageSeverity sev : MessageSeverity.values()) {
            Tracy.message(sev, "Log " + sev.name(), 0x88CCFF);
        }

        try (ZoneScope zone = Tracy.zone("OuterZone \uD83D\uDE80", 0xFF8800)) {
            zone.text("details \u4E2D\u6587 \uD83C\uDF89")
                    .name("DynamicName \uD83D\uDD25")
                    .color(0x00FF88)
                    .value(123L);
        }

        try (TracyLock lock = Tracy.createLock("RenderQueueLock")) {
            assertTrue(lock.isAvailable());
            lock.setCustomName("RenderQueueMutex");
            lock.beforeLock();
            lock.afterLock();
            lock.beforeUnlock();
            lock.afterTryLock(true);
        }

        try (TracySharedLock rwLock = Tracy.createSharedLock("AssetRegistryRWLock")) {
            assertTrue(rwLock.isAvailable());
            rwLock.setCustomName("AssetRW");
            rwLock.beforeSharedLock();
            rwLock.afterSharedLock();
            rwLock.beforeSharedUnlock();
            rwLock.afterTrySharedLock(true);
            rwLock.beforeLock();
            rwLock.afterLock();
            rwLock.beforeUnlock();
            rwLock.afterTryLock(false);
        }

        TracyGpuContext gpu = Tracy.createGpuContext(GpuContextType.VULKAN, Tracy.getTime(), 1.0f);
        assertTrue(gpu.isAvailable());
        gpu.setName("MainVulkanQueue");
        SourceLocation gpuLoc = Tracy.sourceLocation("GpuShadowPass");
        gpu.zoneBegin(gpuLoc, (short) 1);
        gpu.zoneEnd((short) 2);
        gpu.emitGpuTime((short) 1, Tracy.getTime());
        gpu.emitGpuTime((short) 2, Tracy.getTime());
        gpu.calibrate(Tracy.getTime(), 0L);
        gpu.timeSync(Tracy.getTime());

        ExecutorService poolExec = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch latch = new CountDownLatch(4);
            for (int t = 0; t < 4; t++) {
                poolExec.execute(new Runnable() {
                    @Override
                    public void run() {
                        latch.countDown();
                    }
                });
            }
            assertTrue(latch.await(5, TimeUnit.SECONDS));

            List<Future<Boolean>> futures = new ArrayList<Future<Boolean>>();
            for (int t = 0; t < 4; t++) {
                final int idx = t;
                futures.add(poolExec.submit(new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        Tracy.setThreadName("worker-" + idx);
                        try (ZoneScope z = Tracy.zone("WorkerJob")) {
                            z.value(idx);
                        }
                        return Boolean.TRUE;
                    }
                }));
            }
            for (Future<Boolean> f : futures) {
                assertTrue(f.get());
            }
        } finally {
            poolExec.shutdownNow();
        }
    }

    @Test
    void inactiveZoneReturnsNoOp() {
        SourceLocation loc = Tracy.sourceLocation("InactiveZone");
        try (ZoneScope scope = Tracy.zone(loc, false)) {
            assertFalse(scope.isActive());
            scope.text("ignored").color(0).value(1L);
        }

        long[] staleCtx = new long[] {0x1_0000_0001L, 42L};
        TracyNatives.nativeZoneBegin(0L, true, staleCtx);
        assertArrayEquals(new long[] {0L, 0L}, staleCtx);

        // Native boundary must safely ignore undersized or non-multiple-of-4 frame images.
        ByteBuffer tinyBuf = ByteBuffer.allocateDirect(16);
        TracyNatives.nativeFrameImageBuffer(tinyBuf, 8, 8, 0, false);
        TracyNatives.nativeFrameImageBuffer(tinyBuf, 6, 6, 0, false);
        TracyNatives.nativeFrameImageBytes(new byte[16], 8, 8, 0, false);
        TracyNatives.nativeFrameImageBytes(new byte[36], 6, 6, 0, false);
    }
}
