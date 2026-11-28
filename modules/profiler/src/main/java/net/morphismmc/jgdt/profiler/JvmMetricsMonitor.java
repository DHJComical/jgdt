package net.morphismmc.jgdt.profiler;

import java.lang.management.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Zero-dependency JVM telemetry monitor reporting Heap, NonHeap, DirectBuffer, LiveThreads,
 * and GC pause metrics to all active {@link Profiler} backends.
 */
public final class JvmMetricsMonitor implements AutoCloseable {

    private static final double BYTES_TO_MIB = 1.0 / (1024.0 * 1024.0);

    private final MemoryMXBean memoryBean;
    private final ThreadMXBean threadBean;
    private final List<GarbageCollectorMXBean> gcBeans;
    private final List<BufferPoolMXBean> bufferPools;
    private final Map<String, long[]> lastGcState = new HashMap<String, long[]>();

    private final AtomicBoolean closed = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;

    public JvmMetricsMonitor() {
        this.memoryBean = ManagementFactory.getMemoryMXBean();
        this.threadBean = ManagementFactory.getThreadMXBean();
        this.gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        this.bufferPools = ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class);
    }

    public synchronized JvmMetricsMonitor start(long intervalMs) {
        if (closed.get() || scheduler != null) {
            return this;
        }
        long period = intervalMs > 0L ? intervalMs : 100L;
        scheduler = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "jgdt-jvm-metrics-monitor");
                t.setDaemon(true);
                return t;
            }
        });
        scheduler.scheduleAtFixedRate(
                () -> {
                    if (!closed.get()) {
                        sampleNow();
                    }
                },
                0L,
                period,
                TimeUnit.MILLISECONDS);
        return this;
    }

    public synchronized void sampleNow() {
        if (closed.get()) {
            return;
        }
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        if (heap != null) {
            Profiler.plot("JVM Heap (MiB)", heap.getUsed() * BYTES_TO_MIB);
        }
        MemoryUsage nonHeap = memoryBean.getNonHeapMemoryUsage();
        if (nonHeap != null) {
            Profiler.plot("JVM NonHeap (MiB)", nonHeap.getUsed() * BYTES_TO_MIB);
        }

        long directBytes = 0L;
        for (int i = 0; i < bufferPools.size(); i++) {
            BufferPoolMXBean pool = bufferPools.get(i);
            if ("direct".equalsIgnoreCase(pool.getName())) {
                directBytes += Math.max(0L, pool.getMemoryUsed());
            }
        }
        Profiler.plot("JVM DirectBuffer (MiB)", directBytes * BYTES_TO_MIB);
        Profiler.plot("JVM Live Threads", (long) threadBean.getThreadCount());

        long totalGcMs = 0L;
        for (int i = 0; i < gcBeans.size(); i++) {
            GarbageCollectorMXBean gc = gcBeans.get(i);
            long count = Math.max(0L, gc.getCollectionCount());
            long timeMs = Math.max(0L, gc.getCollectionTime());
            totalGcMs += timeMs;

            long[] prev = lastGcState.get(gc.getName());
            if (prev == null) {
                lastGcState.put(gc.getName(), new long[] {count, timeMs});
            } else {
                long deltaCount = count - prev[0];
                long deltaMs = timeMs - prev[1];
                if (deltaCount > 0L) {
                    Profiler.mark("GC [" + gc.getName() + "] +" + deltaCount + " (" + deltaMs + " ms)", 0xFFFF5555);
                }
                prev[0] = count;
                prev[1] = timeMs;
            }
        }
        Profiler.plot("JVM GC Pause (ms)", totalGcMs);
    }

    @Override
    public synchronized void close() {
        if (closed.compareAndSet(false, true) && scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }
}
