# jgdt Samples

Runnable sample applications demonstrating `jgdt` modules with **LWJGL 2 (OpenGL 3.2 Core Profile)** and **LWJGL 3 (Vulkan)**.

## Overview

| Sample | Graphics Stack | Modules Demonstrated | Primary Entry Point |
| :--- | :--- | :--- | :--- |
| [lwjgl2-opengl](lwjgl2-opengl/build.gradle.kts) | Java 8 + LWJGL `2.9.3` (OpenGL 3.2 Core Profile) | `jgdt-renderdoc` | [`Lwjgl2RenderDocDemo`](lwjgl2-opengl/src/main/java/net/morphismmc/jgdt/samples/lwjgl2/Lwjgl2RenderDocDemo.java) |
| [lwjgl3-vulkan](lwjgl3-vulkan/build.gradle.kts) | LWJGL `3.3.6` (GLFW + Vulkan `1.0`) | `jgdt-renderdoc`, `jgdt-tracy`, `jgdt-nvtx`, `jgdt-jfr`, `jgdt-aftermath` | [`Lwjgl3VulkanSample`](lwjgl3-vulkan/src/main/java/net/morphismmc/jgdt/samples/lwjgl3/Lwjgl3VulkanSample.java) |

---

## 1. `lwjgl2-opengl` (`Lwjgl2RenderDocDemo`)

Demonstrates passive (`RenderDoc.attach()`) and active (`RenderDoc.load()`) RenderDoc integration on LWJGL 2, using `CaptureScope`, `triggerCapture()`, custom capture file templates, and capture inspection via `getCapture(index)`.

> [!IMPORTANT]
> LWJGL 2's bundled native libraries require a **Java 8** runtime, and RenderDoc requires an explicit **OpenGL 3.2+ Core Profile** context (`new ContextAttribs(3, 2).withForwardCompatible(true).withProfileCore(true)`).

### Running

```bash
./gradlew :samples:lwjgl2-opengl:run -Pjgdt.sampleJavaHome=/path/to/jdk8
```

Optional CLI flags (pass via `--args="..."`):

| Flag | Behavior |
| :--- | :--- |
| `--attach-only` | Uses `RenderDoc.attach()` instead of `RenderDoc.load()` (ideal when launching from the RenderDoc UI) |
| `--auto-capture <frame>` | Automatically captures the specified frame number via `CaptureScope` and exits cleanly |

### Controls & Output

| Key | Action |
| :--- | :--- |
| `SPACE` | Captures the current frame with `CaptureScope` (`setTitle(...)`) |
| `T` | Calls `rdoc.triggerCapture()` to capture the next frame |
| `F12` / `PrintScreen` | Configured RenderDoc overlay capture hotkeys |
| `ESC` | Exits the demo cleanly |

Captures are written using the template `build/captures/lwjgl2_demo` inside `samples/lwjgl2-opengl/`.

---

## 2. `lwjgl3-vulkan` (`Lwjgl3VulkanSample`)

Demonstrates multi-tool instrumentation alongside LWJGL 3 + Vulkan:

- **RenderDoc**: Calls `RenderDoc.enableVulkanImplicitLayer()` before `vkCreateInstance`, attaches passively via `RenderDoc.attach()`, and extracts `RENDERDOC_DevicePointer` with `RenderDoc.devicePointerFromVkInstance(vkInstance.address())`.
- **Tracy**: Sets thread names (`MainThread`, `VkWorker-N`), caches `SourceLocation` handles (`VulkanFrameLoop`, `CommandBufferRecord`), configures and plots `WorkerDurationUs`, tracks off-heap staging memory via `Tracy.memoryAllocNamed` / `memoryFreeNamed` (`VkStagingBuffer`), and marks frames (`Tracy.frameMark()`).
- **NVTX**: Emits colored `NvtxRange` scopes (`VkFrame#N`, `RecordCmdBuf`) across main and worker threads.
- **JFR**: Emits custom `jgdt.Zone`, `jgdt.PlotLong`, and `jgdt.Frame` JDK Flight Recorder events (`Jfr.get()`) on Java 11+.
- **Aftermath**: Initializes GPU crash dump monitoring (`Aftermath.load()`, `enableGpuCrashDumps`) before `vkCreateInstance` and records per-frame breadcrumb markers (`recordMarker`).

### Running

- **Interactive / profiler-attached mode** (runs 60 frames at ~60 FPS so you can connect the Tracy Profiler GUI, NVIDIA Nsight Systems, or RenderDoc):
  ```bash
  ./gradlew :samples:lwjgl3-vulkan:run
  ```
- **Headless CI verification mode** (runs 5 frames with no sleep; gracefully skips Vulkan instance creation if no Vulkan ICD or display server is available):
  ```bash
  ./gradlew :samples:lwjgl3-vulkan:run --args="--headless-verify"
  ```
