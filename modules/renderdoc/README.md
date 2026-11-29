# jgdt-renderdoc

Zero-dependency Java 8+ bindings for the [RenderDoc](https://renderdoc.org/) In-Application API (`renderdoc_app.h` 1.0–1.7), with Java 25+ Panama FFM Multi-Release acceleration.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-renderdoc:0.1.0` |
| **Target Platforms** | Windows (`x86_64`, `aarch64`), Linux (`x86_64`, `aarch64`) |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.renderdoc` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-renderdoc:0.1.0")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `RenderDoc.attach()` | Passively connects to an already-injected RenderDoc instance (no-op if absent) |
| `RenderDoc.load()` / `load(Path)` | Actively discovers and loads `renderdoc.dll` / `librenderdoc.so` before device creation |
| `RenderDoc.enableVulkanImplicitLayer()` | Sets `ENABLE_VULKAN_RENDERDOC_CAPTURE=1` before `vkCreateInstance` |
| `RenderDoc.devicePointerFromVkInstance(long)` | Extracts `RENDERDOC_DevicePointer` from a native `VkInstance` handle |
| `rdoc.captureFrame(...)` / `CaptureScope` | Try-with-resources frame capture scope with `setTitle(...)` and `discard()` |
| `CaptureOption` / `OverlayBits` / `InputButton` | Configure capture options, overlay visibility, and hotkeys |
| `launchReplayUI(...)` / `showReplayUI()` | Launch or focus the RenderDoc Replay UI from the target process |
| `setObjectAnnotation` / `setGLObjectAnnotation` / `setCommandAnnotation` | Attach RenderDoc 1.7.0+ key/value/vector annotations to GPU objects and command buffers |

## Usage

Call `RenderDoc.attach()`, `RenderDoc.load()`, or `RenderDoc.enableVulkanImplicitLayer()` **before** creating your OpenGL, Vulkan, or Direct3D context:

```java
// Vulkan only: activate the implicit layer before vkCreateInstance
RenderDoc.enableVulkanImplicitLayer();

// Passive attach (when launched from RenderDoc UI) or active discovery via load()
RenderDoc rdoc = RenderDoc.load();

if (rdoc.isAvailable()) {
    rdoc.setCaptureFilePathTemplate("captures/frame");
    rdoc.maskOverlayBits(~0, OverlayBits.ENABLED | OverlayBits.CAPTURE_LIST);

    try (CaptureScope scope = rdoc.captureFrame()) {
        scope.setTitle("Scene Pass");
        renderFrame();
    }

    // RenderDoc 1.7.0+ object & command annotations
    rdoc.setGLObjectAnnotation(0L, 0x0DE1 /* GL_TEXTURE_2D */, texId, "material.name", "stone");
}
```

## Configuration & Notes

| Property / Env | Description |
| :--- | :--- |
| `-Djgdt.renderdoc.path=<path>` | Highest-priority explicit path to `renderdoc.dll` / `librenderdoc.so` or install directory |
| `JGDT_RENDERDOC_PATH`, `RENDERDOC_PATH` | Environment variable fallbacks searched by `RenderDoc.load()` before OS registry / default paths |
| `-Djgdt.jni.path=<path>` | Override the bundled `jgdt_renderdoc` JNI/FFM bridge binary |

> [!IMPORTANT]
> **LWJGL 2 / Legacy OpenGL**: You must explicitly request **OpenGL 3.2+ Core Profile** (`new ContextAttribs(3, 2).withForwardCompatible(true).withProfileCore(true)`). Compatibility contexts below 3.2 are ignored by RenderDoc.
