package net.morphismmc.jgdt.itt;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class IttTest {

    @Test
    void nativeLibraryLoadsAndDomainTasksFramesCountersWork() {
        assertTrue(Itt.isAvailable(), "jgdt_itt native library should load");
        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        if (javaFeature >= 25) {
            assertTrue(Itt.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
        }

        Itt.setThreadName("jgdt-itt-test-thread");
        IttDomain domain = Itt.domain("jgdt.itt.test");
        assertTrue(domain.isAvailable());
        assertEquals("jgdt.itt.test", domain.getName());

        IttStringHandle h1 = domain.stringHandle("RenderPass");
        IttStringHandle h2 = domain.stringHandle("RenderPass");
        assertSame(h1, h2);

        try (IttFrameScope frame = domain.frame()) {
            assertTrue(frame.isActive());
            try (IttTaskScope task = domain.task(h1)) {
                assertEquals(h1.isValid(), task.isActive());
                domain.marker("DrawSubmitted", IttScope.TASK);
            }
        }

        try (IttCounter counter = Itt.counter("DrawCalls", "jgdt.itt.test", IttCounterType.U64)) {
            counter.setValue(10L);
            counter.increment(5L);
            counter.decrement(2L);
        }

        domain.setEnabled(true);
        assertTrue(domain.isEnabled());
        domain.setEnabled(false);
        assertFalse(domain.isEnabled());

        Itt.pauseCollection();
        Itt.resumeCollection();
    }

    @Test
    void disabledDomainDegradesGracefully() {
        IttDomain disabled = new IttDomain("noop", 0L);
        assertFalse(disabled.isAvailable());
        assertFalse(disabled.isEnabled());
        assertFalse(disabled.stringHandle("x").isValid());
        assertFalse(disabled.task("x").isActive());
        assertFalse(disabled.frame().isActive());
        disabled.marker("m", IttScope.GLOBAL);
    }
}
