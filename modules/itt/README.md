# jgdt-itt

Zero-dependency Java 8+ bindings for Intel Instrumentation and Tracing Technology ([ittapi](https://github.com/intel/ittapi) `v3.28.4`, statically linked `ittnotify_static.c`) for Intel VTune Profiler and Intel GPA, with Java 25+ Panama FFM Multi-Release acceleration and automatic `ServiceLoader` integration for `jgdt-profiler`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-itt:0.1.0` |
| **Target Platforms** | Windows, Linux, macOS (`x86_64`, `aarch64`) |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.itt` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-itt:0.1.0")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Itt.domain(String)` / `IttDomain` | Create named ITT domains with per-domain enable/disable toggles (`setEnabled`, `isEnabled`) |
| `domain.task(...)` / `IttTaskScope` | Try-with-resources task ranges (plus manual `beginTask` / `endTask`) |
| `domain.frame()` / `IttFrameScope` | Try-with-resources frame boundary scopes (plus manual `beginFrame` / `endFrame`) |
| `domain.stringHandle(String)` | Cached `IttStringHandle` interning for zero-lookup hot-path tasks and markers |
| `domain.marker(String, IttScope)` | Instant timeline markers scoped by `IttScope` (`GLOBAL`, `TRACK_GROUP`, `TRACK`, `TASK`, `MARKER`) |
| `Itt.counter(...)` / `IttCounter` | Thread-safe typed counters (`IttCounterType`: `U64`, `S64`, `U32`, `S32`, `U16`, `S16`, `FLOAT`, `DOUBLE`) |
| `Itt.pauseCollection` / `resumeCollection` / `detachCollection` | Programmatically control VTune data collection windows |
| `Itt.setThreadName(String)` | Assign readable OS thread names in VTune and GPA timelines |

## Usage

```java
Itt.setThreadName("RenderThread");
IttDomain domain = Itt.domain("MyEngine.Render");

try (IttCounter drawCalls = Itt.counter("DrawCalls", domain.getName(), IttCounterType.U64);
     IttFrameScope frame = domain.frame();
     IttTaskScope task = domain.task("ShadowPass")) {
    drawCalls.setValue(64L);
    renderShadows();
    domain.marker("ShadowsComplete", IttScope.TASK);
}
```

## Configuration & Notes

- **Unified Facade**: Ships `META-INF/services/net.morphismmc.jgdt.profiler.ProfilerBackend`, automatically discovered when `jgdt-profiler` is on the classpath.
- **Custom Collector Library**: Override the Intel collector library via `-Djgdt.itt.path=<path>` (sets `INTEL_LIBITTNOTIFY64`).
- **JNI Override**: Override the bundled `jgdt_itt` bridge via `-Djgdt.jni.path=<path>`.
