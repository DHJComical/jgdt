package net.morphismmc.jgdt.jfr;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JfrTest {

    @Test
    void noOpContractNeverThrows() {
        Jfr noop = Jfr.noOp();
        assertFalse(noop.isAvailable());
        assertFalse(noop.isRecording());
        try (JfrZoneScope scope = noop.zone("NoOpPass", 0xFF00FF00)) {
            assertFalse(scope.isActive());
            assertSame(JfrZoneScope.NO_OP, scope);
        }
        noop.zone(null);
        noop.mark("Mark");
        noop.mark(null);
        noop.frameMark();
        noop.plot("Double", 1.5);
        noop.plot("Long", 10L);
        noop.plot(null, 1.0);
        noop.plot(null, 1L);
    }

    @Test
    void idleFastPathSkipsAllocationWhenNotRecording() {
        Jfr jfr = Jfr.get();
        assertEquals(isActiveJfrExpected(), jfr.isAvailable());
        assertFalse(jfr.isRecording());

        try (JfrZoneScope scope = jfr.zone("IdleZone", 0xFF123456)) {
            assertFalse(scope.isActive());
            assertSame(JfrZoneScope.NO_OP, scope);
        }
        jfr.mark("IdleMark");
        jfr.frameMark();
        jfr.plot("IdleDouble", 3.14);
        jfr.plot("IdleLong", 99L);
    }

    @Test
    void recordsAndReadsBackAllFiveEventTypesOnJava11Plus(@TempDir Path tempDir) throws Exception {
        if (!isActiveJfrExpected()) {
            return;
        }

        Class<?> recordingClass = Class.forName("jdk.jfr.Recording");
        Object recording = recordingClass.getConstructor().newInstance();
        Method enable = recordingClass.getMethod("enable", String.class);
        enable.invoke(recording, "jgdt.Zone");
        enable.invoke(recording, "jgdt.Mark");
        enable.invoke(recording, "jgdt.Frame");
        enable.invoke(recording, "jgdt.PlotDouble");
        enable.invoke(recording, "jgdt.PlotLong");

        Path jfrFile = tempDir.resolve("jgdt-test.jfr");
        try {
            recordingClass.getMethod("start").invoke(recording);

            Jfr jfr = Jfr.get();
            assertTrue(jfr.isAvailable());
            assertTrue(jfr.isRecording());

            try (JfrZoneScope scope = jfr.zone("ShadowPass", 0xFF33AAFF)) {
                assertTrue(scope.isActive());
                jfr.mark("Draw", 0xFFFF0000);
                jfr.plot("FPS", 120.5);
                jfr.plot("DrawCalls", 42L);
            }
            jfr.frameMark();

            JfrProfilerBackend backend = new JfrProfilerBackend();
            assertEquals("jfr", backend.getName());
            assertTrue(backend.isAvailable());
            Object token = backend.pushZone("BackendPass", 0xFF112233);
            assertNotNull(token);
            backend.mark("BackendMark", 0xFF445566);
            backend.plot("BackendDouble", 64.25);
            backend.plot("BackendLong", 77L);
            backend.popZone(token);
            backend.frameMark();

            recordingClass.getMethod("stop").invoke(recording);
            recordingClass.getMethod("dump", Path.class).invoke(recording, jfrFile);
        } finally {
            recordingClass.getMethod("close").invoke(recording);
        }

        Jfr jfr = Jfr.get();
        assertFalse(jfr.isRecording());
        try (JfrZoneScope afterStop = jfr.zone("AfterStop")) {
            assertFalse(afterStop.isActive());
        }

        Class<?> recordingFileClass = Class.forName("jdk.jfr.consumer.RecordingFile");
        @SuppressWarnings("unchecked")
        List<Object> events = (List<Object>)
                recordingFileClass.getMethod("readAllEvents", Path.class).invoke(null, jfrFile);

        Class<?> recordedEventClass = Class.forName("jdk.jfr.consumer.RecordedEvent");
        Class<?> eventTypeClass = Class.forName("jdk.jfr.EventType");
        Method getEventType = recordedEventClass.getMethod("getEventType");
        Method getName = eventTypeClass.getMethod("getName");
        Method getString = recordedEventClass.getMethod("getString", String.class);
        Method getInt = recordedEventClass.getMethod("getInt", String.class);
        Method getLong = recordedEventClass.getMethod("getLong", String.class);
        Method getDouble = recordedEventClass.getMethod("getDouble", String.class);

        Map<String, Integer> zoneColors = new HashMap<String, Integer>();
        Map<String, Integer> markColors = new HashMap<String, Integer>();
        Map<String, Double> doublePlots = new HashMap<String, Double>();
        Map<String, Long> longPlots = new HashMap<String, Long>();
        long prevFrameIndex = -1L;
        int frameCount = 0;

        for (Object ev : events) {
            String typeName = (String) getName.invoke(getEventType.invoke(ev));
            if ("jgdt.Zone".equals(typeName)) {
                zoneColors.put((String) getString.invoke(ev, "name"), (Integer) getInt.invoke(ev, "color"));
            } else if ("jgdt.Mark".equals(typeName)) {
                markColors.put((String) getString.invoke(ev, "name"), (Integer) getInt.invoke(ev, "color"));
            } else if ("jgdt.PlotDouble".equals(typeName)) {
                doublePlots.put((String) getString.invoke(ev, "name"), (Double) getDouble.invoke(ev, "value"));
            } else if ("jgdt.PlotLong".equals(typeName)) {
                longPlots.put((String) getString.invoke(ev, "name"), (Long) getLong.invoke(ev, "value"));
            } else if ("jgdt.Frame".equals(typeName)) {
                long idx = (Long) getLong.invoke(ev, "frameIndex");
                assertTrue(idx > prevFrameIndex, "Frame indices should be strictly increasing");
                prevFrameIndex = idx;
                frameCount++;
            }
        }

        assertEquals(Integer.valueOf(0xFF33AAFF), zoneColors.get("ShadowPass"));
        assertEquals(Integer.valueOf(0xFF112233), zoneColors.get("BackendPass"));
        assertEquals(Integer.valueOf(0xFFFF0000), markColors.get("Draw"));
        assertEquals(Integer.valueOf(0xFF445566), markColors.get("BackendMark"));
        assertEquals(120.5, doublePlots.get("FPS"), 1e-6);
        assertEquals(64.25, doublePlots.get("BackendDouble"), 1e-6);
        assertEquals(Long.valueOf(42L), longPlots.get("DrawCalls"));
        assertEquals(Long.valueOf(77L), longPlots.get("BackendLong"));
        assertEquals(2, frameCount);
    }

    private static boolean isActiveJfrExpected() {
        // The active implementation ships only in the META-INF/versions/11 tier;
        // jdk.jfr classes backported to OpenJDK 8u262+ still resolve to NoOpJfr.
        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        return javaFeature >= 11 && isJdkJfrAvailable();
    }

    private static boolean isJdkJfrAvailable() {
        try {
            Class<?> frClass = Class.forName("jdk.jfr.FlightRecorder");
            return Boolean.TRUE.equals(frClass.getMethod("isAvailable").invoke(null));
        } catch (Throwable t) {
            return false;
        }
    }
}
