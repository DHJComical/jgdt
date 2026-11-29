package net.morphismmc.jgdt.profiler;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ProfilerTest {

    @Test
    void autoDiscoveryFindsAvailableBackendsAndFansOutToCustomBackend() throws Exception {
        List<ProfilerBackend> active = Profiler.getActiveBackends();
        assertFalse(active.isEmpty(), "Expected at least Tracy/NVTX/ITT/JFR backends in test classpath");

        // jdk.jfr alone is not enough: the jfr backend activates only on the
        // META-INF/versions/11 tier (jdk.jfr is also present on OpenJDK 8u262+).
        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        boolean expectJfrBackend = false;
        if (javaFeature >= 11) {
            try {
                Class<?> frClass = Class.forName("jdk.jfr.FlightRecorder");
                expectJfrBackend =
                        Boolean.TRUE.equals(frClass.getMethod("isAvailable").invoke(null));
            } catch (Throwable ignored) {
            }
        }
        if (expectJfrBackend) {
            boolean foundJfr = false;
            for (ProfilerBackend b : active) {
                if ("jfr".equals(b.getName())) {
                    foundJfr = true;
                    break;
                }
            }
            assertTrue(foundJfr, "Expected 'jfr' backend to be auto-discovered on Java 11+");
        }

        final List<String> events = new ArrayList<String>();
        ProfilerBackend mock = new ProfilerBackend() {
            @Override
            public String getName() {
                return "mock";
            }

            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public Object pushZone(String name, int argbColor) {
                events.add("push:" + name);
                return name;
            }

            @Override
            public void popZone(Object token) {
                events.add("pop:" + token);
            }

            @Override
            public void mark(String name, int argbColor) {
                events.add("mark:" + name);
            }

            @Override
            public void frameMark() {
                events.add("frameMark");
            }

            @Override
            public void plot(String name, double value) {
                events.add("plotD:" + name);
            }

            @Override
            public void plot(String name, long value) {
                events.add("plotL:" + name);
            }

            @Override
            public void setThreadName(String name) {
                events.add("thread:" + name);
            }
        };

        Profiler.registerBackend(mock);
        try {
            Profiler.setThreadName("profiler-test-thread");
            try (ProfileScope scope = Profiler.zone("RenderFrame", 0xFF3399FF)) {
                assertTrue(scope.isActive());
                Profiler.mark("Draw", 0xFFFF0000);
                Profiler.plot("FPS", 120.0);
                Profiler.plot("DrawCalls", 42L);
            }
            Profiler.frameMark();

            ExecutorService exec = Executors.newSingleThreadExecutor();
            try {
                TracingExecutor.wrap(exec, "AsyncWorkerTask", 0xFFAA33).execute(new Runnable() {
                    @Override
                    public void run() {}
                });
                exec.shutdown();
                assertTrue(exec.awaitTermination(5, TimeUnit.SECONDS));
            } finally {
                exec.shutdownNow();
            }

            try (JvmMetricsMonitor monitor = new JvmMetricsMonitor()) {
                monitor.sampleNow();
            }

            assertTrue(events.contains("thread:profiler-test-thread"));
            assertTrue(events.contains("push:RenderFrame"));
            assertTrue(events.contains("pop:RenderFrame"));
            assertTrue(events.contains("push:AsyncWorkerTask"));
            assertTrue(events.contains("pop:AsyncWorkerTask"));
            assertTrue(events.contains("mark:Draw"));
            assertTrue(events.contains("plotD:FPS"));
            assertTrue(events.contains("plotL:DrawCalls"));
            assertTrue(events.contains("frameMark"));
            assertTrue(events.contains("plotD:JVM Heap (MiB)"));
            assertTrue(events.contains("plotL:JVM Live Threads"));
        } finally {
            Profiler.unregisterBackend("mock");
        }
        assertEquals(active.size(), Profiler.getActiveBackends().size());
    }
}
