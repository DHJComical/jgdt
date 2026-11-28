# jgdt-renderdoc

Java 8+ zero-dependency bindings for the RenderDoc In-Application API (`renderdoc_app.h` 1.0–1.7).

## Usage

Call `RenderDoc.attach()` or `RenderDoc.load()` **before** creating your OpenGL/D3D/Vulkan context:

```java
// Passive attach (when launched from RenderDoc UI)
RenderDoc rdoc = RenderDoc.attach();

// Active discovery/load (property -> env -> Windows registry -> default install dirs)
// RenderDoc rdoc = RenderDoc.load();

// Vulkan: enable implicit layer BEFORE vkCreateInstance
// RenderDoc.enableVulkanImplicitLayer();

if (rdoc.isAvailable()) {
    rdoc.setCaptureFilePathTemplate("captures/frame");
    try (CaptureScope scope = rdoc.captureFrame()) {
        scope.setTitle("Scene Pass");
        renderFrame();
    }
    // RenderDoc 1.7.0+ object & command annotations:
    rdoc.setGLObjectAnnotation(0L, 0x1701 /* GL_TEXTURE */, texId, "material.name", "stone");
}
```

### Overrides & Notes
- `-Djgdt.renderdoc.path=<path>` (or env `JGDT_RENDERDOC_PATH` / `RENDERDOC_PATH`): explicit `renderdoc.dll` / `librenderdoc.so` path for `RenderDoc.load()`.
- **LWJGL 2**: You must explicitly request OpenGL 3.2+ Core Profile (`new ContextAttribs(3, 2).withForwardCompatible(true).withProfileCore(true)`); compatibility contexts below 3.2 are not captured by RenderDoc.
