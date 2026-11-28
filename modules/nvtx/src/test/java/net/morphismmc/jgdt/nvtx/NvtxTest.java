package net.morphismmc.jgdt.nvtx;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Locale;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class NvtxTest {

    @Test
    void nativeLibraryLoadsAndGlobalAnnotationsWork() {
        Assumptions.assumeTrue(
                !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"),
                "No bundled macOS native for jgdt_nvtx");
        assertTrue(Nvtx.isAvailable(), "jgdt_nvtx native library should load");
        String spec = System.getProperty("java.specification.version", "8");
        int javaFeature = spec.startsWith("1.") ? 8 : Integer.parseInt(spec);
        if (javaFeature >= 25) {
            assertTrue(Nvtx.isFfmActive(), "Panama FFM replacement should be active on Java " + javaFeature);
        }

        Nvtx.nameCurrentThread("jgdt-nvtx-test-thread");
        Nvtx.nameCategory(1, "Render");
        Nvtx.mark("Frame Start", NvtxColors.CYAN, 1);

        try (NvtxRange outer = Nvtx.range("OuterPass", NvtxColors.GREEN)) {
            assertTrue(outer.isActive());
            try (NvtxRange inner = Nvtx.range("InnerPass", NvtxColors.rgb(255, 128, 0), 1)) {
                assertTrue(inner.isActive());
            }
        }

        long id = Nvtx.startRange("AsyncJob", NvtxColors.MAGENTA, 1);
        Nvtx.endRange(id);

        int depth = Nvtx.pushRange("ManualPush");
        assertTrue(
                depth >= 0 || depth == -2, "Expected stack depth >= 0 or NVTX_NO_PUSH_POP_TRACKING (-2), got " + depth);
        int popDepth = Nvtx.popRange();
        assertTrue(popDepth >= 0 || popDepth == -2);
    }

    @Test
    void domainScopesAndRegisteredStringsWork() {
        try (NvtxDomain domain = Nvtx.domain("jgdt.nvtx.test")) {
            assertEquals("jgdt.nvtx.test", domain.getName());
            domain.nameCategory(2, "Physics");

            NvtxStringHandle handle = domain.registerString("StepSimulation");
            try (NvtxRange range = domain.range(handle, NvtxColors.BLUE, 2)) {
                assertEquals(domain.isAvailable(), range.isActive());
                domain.mark(handle, NvtxColors.YELLOW, 2);
            }

            long rangeId = domain.startRange("AsyncDomainTask");
            domain.endRange(rangeId);
        }
    }

    @Test
    void noOpDomainDegradesGracefully() {
        NoOpNvtxDomain noOp = new NoOpNvtxDomain("disabled");
        assertFalse(noOp.isAvailable());
        assertEquals("disabled", noOp.getName());
        assertEquals(-1, noOp.pushRange("x"));
        assertEquals(-1, noOp.popRange());
        assertFalse(noOp.range("x").isActive());
        assertEquals(0L, noOp.startRange("x"));
        noOp.endRange(1L);
        noOp.mark("x");
        assertFalse(noOp.registerString("x").isValid());
        noOp.nameCategory(1, "cat");
        noOp.close();
    }
}
