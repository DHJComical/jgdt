# Changelog

All notable changes to **jgdt** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and each module follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html) independently (tags are structured as `<module>/v<version>`; `jgdt-tracy` prefixes its upstream Tracy client version, e.g. `0.15.0-0.1.0`).

## [Unreleased]

### Added

- `AGENTS.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, `samples/README.md`, and `.github/` PR and Issue templates.
- Unified documentation across the root `README.md` and all six module READMEs (`renderdoc`, `tracy`, `nvtx`, `itt`, `pix`, `profiler`).

### Changed

- Updated `NOTICE` third-party paths to align with `native/build.zig` and `native/build.zig.zon`.

## [0.1.0] / tracy [0.15.0-0.1.0]

### Added

- **Core Architecture**:
  - Declarative single-source-of-truth bindings generator (`BindingSpecs` / `GenerateBindingsTask`) emitting synchronized plain-C ABI headers, stack-buffered C11 JNI forwarding shells, Java 8 JNI classes, and Java 25+ Panama FFM (`META-INF/versions/25`) Multi-Release classes.
  - Lock-safe, content-hashed `NativeLoader` with `.sha256` sidecar verification, `NOFOLLOW_LINKS` checks, owner-only permissions, and `-Djgdt.cache.dir` / `-Djgdt.jni.path` overrides.
  - Reproducible cross-compilation across Windows, Linux, and macOS (`x86_64`, `aarch64`) using auto-cached, SHA-256-verified Zig `0.17.1`.
- **`jgdt-renderdoc` (`0.1.0`)**: Java 8+ bindings for the RenderDoc In-Application API (`renderdoc_app.h` 1.0–1.7), including passive `attach()`, active `load()`, Vulkan implicit layer activation, `VkInstance` device-pointer extraction, `CaptureScope`, capture/overlay configuration, Replay UI launch/show, and RenderDoc 1.7.0 object/GL/command annotations.
- **`jgdt-tracy` (`0.15.0-0.1.0`)**: Java 8+ bindings for Tracy `v0.15.0`, including `ZoneScope`, zero-allocation `zoneBeginRaw`/`zoneEndRaw`, cached `SourceLocation`, pre-interned `TracyPlot`/`TracyMemoryPool`/`TracyFrameMark`, `frameImage` thumbnails, `TracyLock`/`TracySharedLock`, `TracyGpuContext`, fiber markers, and `ProfilerBackend` SPI integration.
- **`jgdt-nvtx` (`0.1.0`)**: Java 8+ bindings for NVIDIA NVTX3 `v3.7.0`, including `NvtxDomain`, `NvtxRange`, `NvtxStringHandle`, push/pop and cross-thread start/end ranges, marks, categories, `NvtxColors`, and `ProfilerBackend` SPI integration.
- **`jgdt-itt` (`0.1.0`)**: Java 8+ bindings for Intel `ittapi` `v3.28.4`, including `IttDomain`, `IttTaskScope`, `IttFrameScope`, `IttStringHandle`, `IttCounter`, scoped markers, collection pause/resume/detach controls, and `ProfilerBackend` SPI integration.
- **`jgdt-pix` (`0.1.0`)**: Java 8+ bindings for Microsoft `WinPixEventRuntime` `1.0.240308001` on Windows (`x86_64`, `aarch64`), including `attach()`, `load()`, GPU/timing capturer loading, `PixEventScope`, markers, counters, programmatic captures, and `ProfilerBackend` SPI integration.
- **`jgdt-profiler` (`0.1.0`)**: Optional pure-Java `ServiceLoader` facade (`Profiler`, `ProfileScope`, `TracingExecutor`, `JvmMetricsMonitor`) fanning out instrumentation across all active backends on the runtime classpath.
- **Samples**: `samples/lwjgl2-opengl` (Java 8 + OpenGL 3.2 Core Profile RenderDoc demo) and `samples/lwjgl3-vulkan` (Vulkan + RenderDoc + Tracy + NVTX demo with `--headless-verify` CI mode).
