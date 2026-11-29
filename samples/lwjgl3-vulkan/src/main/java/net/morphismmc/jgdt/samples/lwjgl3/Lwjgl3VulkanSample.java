package net.morphismmc.jgdt.samples.lwjgl3;

import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.morphismmc.jgdt.aftermath.Aftermath;
import net.morphismmc.jgdt.aftermath.AftermathFlags;
import net.morphismmc.jgdt.jfr.Jfr;
import net.morphismmc.jgdt.jfr.JfrZoneScope;
import net.morphismmc.jgdt.nvtx.Nvtx;
import net.morphismmc.jgdt.nvtx.NvtxColors;
import net.morphismmc.jgdt.nvtx.NvtxRange;
import net.morphismmc.jgdt.renderdoc.RenderDoc;
import net.morphismmc.jgdt.tracy.PlotFormat;
import net.morphismmc.jgdt.tracy.SourceLocation;
import net.morphismmc.jgdt.tracy.Tracy;
import net.morphismmc.jgdt.tracy.ZoneScope;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;

/**
 * LWJGL 3 + Vulkan sample demonstrating:
 * <ul>
 *   <li>{@link RenderDoc#enableVulkanImplicitLayer()} before {@code vkCreateInstance}</li>
 *   <li>{@link RenderDoc#devicePointerFromVkInstance(long)} extraction</li>
 *   <li>{@link Aftermath#load()} and GPU crash dump initialization before {@code vkCreateInstance}, plus per-frame breadcrumbs</li>
 *   <li>Multithreaded {@link Tracy} zones, cached {@link SourceLocation}, plots, and native memory tracking</li>
 *   <li>{@link Nvtx} colored ranges</li>
 *   <li>{@link Jfr} custom JDK Flight Recorder zones, plots, and frame markers</li>
 * </ul>
 */
public final class Lwjgl3VulkanSample {

    private Lwjgl3VulkanSample() {}

    public static void main(String[] args) throws Exception {
        boolean headlessVerify = false;
        for (String arg : args) {
            if ("--headless-verify".equals(arg)) {
                headlessVerify = true;
            }
        }

        // Must be set BEFORE Vulkan loads / vkCreateInstance is called.
        boolean layerEnabled = RenderDoc.enableVulkanImplicitLayer();
        RenderDoc rdoc = RenderDoc.attach();
        Aftermath aftermath = Aftermath.load();
        if (aftermath.isAvailable()) {
            aftermath.setApplicationInfo("jgdt-lwjgl3-vulkan-sample", "0.1.0");
            aftermath.enableGpuCrashDumps(
                    Paths.get("build/aftermath-dumps"),
                    AftermathFlags.WATCHED_API_VULKAN,
                    AftermathFlags.CRASH_DUMP_FEATURE_DEFER_DEBUG_INFO_CALLBACKS);
        }

        Tracy.setThreadName("MainThread");
        Tracy.appInfo("jgdt LWJGL3 Vulkan Sample");
        Tracy.plotConfig("WorkerDurationUs", PlotFormat.NUMBER, false, true, 0x33CC88);
        Jfr jfr = Jfr.get();

        System.out.println("[jgdt-vk] RenderDoc implicitLayerEnv=" + layerEnabled
                + ", attached=" + rdoc.isAvailable()
                + ", tracyAvailable=" + Tracy.isAvailable()
                + ", nvtxAvailable=" + Nvtx.isAvailable()
                + ", jfrAvailable=" + jfr.isAvailable()
                + ", jfrRecording=" + jfr.isRecording()
                + ", aftermathAvailable=" + aftermath.isAvailable()
                + ", aftermathStatus=" + aftermath.getCrashDumpStatus());

        VkInstance vkInstance = tryCreateVulkanInstance();
        if (vkInstance != null) {
            long devicePtr = RenderDoc.devicePointerFromVkInstance(vkInstance.address());
            System.out.println("[jgdt-vk] VkInstance=0x" + Long.toHexString(vkInstance.address())
                    + ", RenderDoc devicePointer=0x" + Long.toHexString(devicePtr));
            if (rdoc.isAvailable()) {
                rdoc.setCaptureFilePathTemplate("build/captures/lwjgl3_vulkan");
                rdoc.startFrameCapture(devicePtr, 0L);
                rdoc.setCaptureTitle("LWJGL3 Vulkan Instance Frame");
                boolean ok = rdoc.endFrameCapture(devicePtr, 0L);
                System.out.println("[jgdt-vk] Vulkan frame capture completed=" + ok);
            }
            VK10.vkDestroyInstance(vkInstance, null);
        } else {
            System.out.println("[jgdt-vk] Vulkan loader/ICD not available; continuing with CPU profiling demo.");
        }

        SourceLocation frameLoc =
                Tracy.sourceLocation("VulkanFrameLoop", "runFrame", "Lwjgl3VulkanSample.java", 88, 0x3399FF);
        SourceLocation workerLoc =
                Tracy.sourceLocation("CommandBufferRecord", "record", "Lwjgl3VulkanSample.java", 99, 0xFF9933);

        ExecutorService workers = Executors.newFixedThreadPool(2);
        int frames = headlessVerify ? 5 : 60;
        try {
            for (int f = 0; f < frames; f++) {
                aftermath.recordMarker("VkFrame#" + f);
                try (NvtxRange nvtxFrame = Nvtx.range("VkFrame#" + f, NvtxColors.CYAN);
                        ZoneScope tracyFrame = Tracy.zone(frameLoc);
                        JfrZoneScope jfrFrame = jfr.zone("VkFrame#" + f, 0xFF33CCFF)) {
                    tracyFrame.value(f);

                    ByteBuffer staging = MemoryUtil.memAlloc(4096);
                    long addr = MemoryUtil.memAddress(staging);
                    Tracy.memoryAllocNamed(addr, 4096L, "VkStagingBuffer");

                    List<Future<Long>> tasks = new ArrayList<Future<Long>>(2);
                    for (int w = 0; w < 2; w++) {
                        final int workerId = w;
                        tasks.add(workers.submit(new Callable<Long>() {
                            @Override
                            public Long call() {
                                Tracy.setThreadName("VkWorker-" + workerId);
                                long startNs = System.nanoTime();
                                try (NvtxRange nr = Nvtx.range("RecordCmdBuf", NvtxColors.ORANGE);
                                        ZoneScope wz = Tracy.zone(workerLoc);
                                        JfrZoneScope jz = jfr.zone("RecordCmdBuf", 0xFFFF9933)) {
                                    wz.text("worker=" + workerId);
                                    long sum = 0L;
                                    for (int k = 0; k < 10_000; k++) {
                                        sum += k;
                                    }
                                    return (System.nanoTime() - startNs) / 1000L + (sum & 0L);
                                }
                            }
                        }));
                    }
                    long totalUs = 0L;
                    for (Future<Long> future : tasks) {
                        totalUs += future.get();
                    }
                    Tracy.plot("WorkerDurationUs", totalUs);
                    jfr.plot("WorkerDurationUs", totalUs);

                    Tracy.memoryFreeNamed(addr, "VkStagingBuffer");
                    MemoryUtil.memFree(staging);
                }
                Tracy.frameMark();
                jfr.frameMark();
                if (!headlessVerify) {
                    Thread.sleep(16L);
                }
            }
        } finally {
            workers.shutdownNow();
            if (aftermath.isAvailable()) {
                aftermath.disableGpuCrashDumps();
            }
        }
        System.out.println("[jgdt-vk] Completed " + frames + " instrumented frames cleanly.");
    }

    private static VkInstance tryCreateVulkanInstance() {
        try {
            if (!GLFW.glfwInit()) {
                return null;
            }
            if (!GLFWVulkan.glfwVulkanSupported()) {
                GLFW.glfwTerminate();
                return null;
            }
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                        .sType(VK10.VK_STRUCTURE_TYPE_APPLICATION_INFO)
                        .pApplicationName(stack.UTF8("jgdt-lwjgl3-vulkan-sample"))
                        .applicationVersion(VK10.VK_MAKE_VERSION(0, 1, 0))
                        .pEngineName(stack.UTF8("jgdt"))
                        .engineVersion(VK10.VK_MAKE_VERSION(0, 1, 0))
                        .apiVersion(VK10.VK_API_VERSION_1_0);

                VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                        .sType(VK10.VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
                        .pApplicationInfo(appInfo);

                PointerBuffer pInstance = stack.mallocPointer(1);
                int err = VK10.vkCreateInstance(createInfo, null, pInstance);
                if (err != VK10.VK_SUCCESS) {
                    System.out.println("[jgdt-vk] vkCreateInstance returned " + err);
                    return null;
                }
                return new VkInstance(pInstance.get(0), createInfo);
            }
        } catch (Throwable t) {
            System.out.println("[jgdt-vk] Vulkan probe skipped: " + t.getMessage());
            return null;
        } finally {
            try {
                GLFW.glfwTerminate();
            } catch (Throwable ignored) {
            }
        }
    }
}
