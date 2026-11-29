package net.morphismmc.jgdt.signpost;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class SignpostTest {

    private static boolean isMacOs() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("mac") || os.contains("darwin");
    }

    @Test
    void noOpContractNeverThrows() {
        Signpost noop = Signpost.noOp();
        assertFalse(noop.isAvailable());
        assertFalse(noop.isEnabled());
        assertEquals(Signpost.INVALID_ID, noop.generateId());
        assertEquals(Signpost.INVALID_ID, noop.makeId(0x1234L));
        try (SignpostIntervalScope scope = noop.interval("NoOpZone")) {
            assertFalse(scope.isActive());
            assertSame(SignpostIntervalScope.NO_OP, scope);
            assertEquals(Signpost.INVALID_ID, scope.getId());
        }
        noop.beginInterval(Signpost.EXCLUSIVE_ID, "Begin");
        noop.endInterval(Signpost.EXCLUSIVE_ID);
        noop.emitEvent("Mark");
        noop.emitEvent(Signpost.EXCLUSIVE_ID, "MarkWithId");
        noop.frameMark();
        noop.plot("Double", 1.25);
        noop.plot("Long", 42L);
        noop.close();
    }

    @Test
    void nullArgumentsAreRejectedOnCreate() {
        assertThrows(NullPointerException.class, () -> Signpost.create(null, "Cat"));
        assertThrows(NullPointerException.class, () -> Signpost.create("Sub", null));
        assertThrows(NullPointerException.class, () -> Signpost.pointsOfInterest(null));
    }

    @Test
    void defaultLogAndCreatedLogDegradeCleanlyOffMacOsAndWorkOnMacOs() {
        boolean mac = isMacOs();

        Signpost def = Signpost.defaultLog();
        assertEquals(mac, def.isAvailable());
        def.emitEvent("DefaultEvent");
        def.frameMark();
        def.plot("FPS", 60.0);
        def.plot("DrawCalls", 10L);
        def.close();
        // Closing defaultLog must be a no-op.
        assertEquals(mac, def.isAvailable());

        try (Signpost poi = Signpost.pointsOfInterest("net.morphismmc.jgdt.test")) {
            assertEquals(mac, poi.isAvailable());
            if (mac) {
                long genId = poi.generateId();
                assertNotEquals(Signpost.INVALID_ID, genId);
                long ptrId = poi.makeId(0x1000L);
                assertNotEquals(Signpost.INVALID_ID, ptrId);
                poi.beginInterval(genId, "ManualBegin");
                poi.endInterval(genId, "ManualEnd");
            } else {
                assertFalse(poi.isEnabled());
                assertEquals(Signpost.INVALID_ID, poi.generateId());
                assertEquals(Signpost.INVALID_ID, poi.makeId(0x1000L));
            }
            try (SignpostIntervalScope scope = poi.interval("TestInterval")) {
                if (!mac) {
                    assertFalse(scope.isActive());
                }
            }
        }
    }

    @Test
    void profilerBackendContract() {
        boolean mac = isMacOs();
        SignpostProfilerBackend backend = new SignpostProfilerBackend();
        assertEquals("signpost", backend.getName());
        assertEquals(mac, backend.isAvailable());

        Object token = backend.pushZone("BackendZone", 0xFF3399FF);
        if (!mac) {
            assertNull(token);
        }
        backend.mark("BackendMark", 0xFFFF0000);
        backend.plot("BackendDouble", 12.5);
        backend.plot("BackendLong", 33L);
        backend.popZone(token);
        backend.frameMark();
        backend.setThreadName("RenderThread");
    }
}
