# jgdt-nvtx

Zero-dependency Java 8+ bindings for NVIDIA Tools Extension ([NVTX3](https://github.com/NVIDIA/NVTX) `v3.7.0`) for NVIDIA Nsight Systems timeline instrumentation, with Java 25+ Panama FFM Multi-Release acceleration and automatic `ServiceLoader` integration for `jgdt-profiler`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-nvtx:0.1.0` |
| **Target Platforms** | Windows (`x86_64`, `aarch64`), Linux (`x86_64`, `aarch64`) |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.nvtx` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-nvtx:0.1.0")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Nvtx.domain(String)` / `NvtxDomain` | Create isolated instrumentation domains (falls back to `NoOpNvtxDomain` if unavailable) |
| `Nvtx.range(...)` / `domain.range(...)` | Try-with-resources thread-local nested ranges (`NvtxRange`) |
| `Nvtx.pushRange(...)` / `popRange()` | Manual push/pop range stack operations |
| `Nvtx.startRange(...)` / `endRange(long)` | Cross-thread start/end range handles |
| `Nvtx.mark(...)` / `domain.mark(...)` | Instantaneous timeline markers with optional color and category |
| `domain.registerString(String)` | Pre-register `NvtxStringHandle` values to minimize overhead on hot paths |
| `Nvtx.nameCategory` / `Nvtx.nameCurrentThread` | Label numeric categories and OS threads in Nsight Systems |
| `NvtxColors` | Standard ARGB color constants (`RED`, `GREEN`, `CYAN`, etc.) and `rgb`/`argb` helpers |

## Usage

```java
Nvtx.nameCurrentThread("RenderThread");

try (NvtxDomain domain = Nvtx.domain("Renderer")) {
    domain.nameCategory(1, "Geometry");
    NvtxStringHandle drawLabel = domain.registerString("DrawScene");

    try (NvtxRange range = domain.range(drawLabel, NvtxColors.GREEN, 1)) {
        drawScene();
    }
    domain.mark("FrameSubmitted", NvtxColors.CYAN, 1);
}
```

## Configuration & Notes

- **Unified Facade**: Ships `META-INF/services/net.morphismmc.jgdt.profiler.ProfilerBackend`, automatically discovered when `jgdt-profiler` is on the classpath.
- **Custom Injection Library**: Override the NVTX injection library via `-Djgdt.nvtx.path=<path>` (sets `NVTX_INJECTION64_PATH`).
- **JNI Override**: Override the bundled `jgdt_nvtx` bridge via `-Djgdt.jni.path=<path>`.
