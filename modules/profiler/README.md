# jgdt-profiler

Optional, pure-Java unified profiling facade and zero-dependency JVM telemetry monitor for `jgdt`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-profiler:0.1.0` |
| **Target Platforms** | Pure Java 8+ (all platforms) |
| **Packaging** | Pure Java JAR (zero runtime dependencies) |
| **Automatic Module Name** | `net.morphismmc.jgdt.profiler` |

## Gradle Dependency

`jgdt-profiler` discovers backends automatically at startup via `ServiceLoader` — add whichever `jgdt` backend modules you want active on the runtime classpath:

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-profiler:0.1.0")

    // Add any subset of backends (auto-discovered via ServiceLoader)
    runtimeOnly("net.morphismmc.jgdt:jgdt-nvtx:0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-itt:0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-pix:0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-signpost:0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-jfr:0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-tracy:0.15.0-0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-tracy:0.15.0-0.1.0:natives-windows-x86_64")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Profiler.zone(...)` / `ProfileScope` | Try-with-resources zone fanned out across all active backends (rolls back on failure) |
| `Profiler.mark(...)` / `frameMark()` | Broadcast instantaneous markers and frame boundaries |
| `Profiler.plot(String, long\|double)` | Emit numeric time-series samples to supporting backends |
| `Profiler.setThreadName(String)` | Propagate readable thread names across active backends |
| `TracingExecutor.wrap(Executor, String)` | Wrap any `Executor` / `ExecutorService` so submitted tasks open a `ProfileScope` |
| `JvmMetricsMonitor` | Daemon monitor plotting Heap, NonHeap, DirectBuffer (MiB), Live Threads, and GC pauses |
| `ProfilerBackend` / `registerBackend(...)` | Custom SPI extension point and manual registration / unregistration |

## Usage

```java
Profiler.setThreadName("RenderThread");

ExecutorService pool = Executors.newFixedThreadPool(4);
Executor tracedPool = TracingExecutor.wrap(pool, "AsyncWorkerTask", 0xFFFFAA33);
tracedPool.execute(() -> processFrame());

try (JvmMetricsMonitor jvm = new JvmMetricsMonitor().start(250L)) {
    try (ProfileScope frame = Profiler.zone("RenderFrame", 0xFF33AAFF)) {
        Profiler.plot("DrawCalls", 128L);
        render();
    }
    Profiler.frameMark();
}
```

## Configuration & Notes

- **Backend Selection**: Control discovered backends via `-Djgdt.profiler.backends=auto|none|tracy,nvtx,itt,pix,signpost,jfr` (default: `auto`), or call `Profiler.reloadAutoBackends()` after modifying the property.
- **Native Initialization**: `Profiler` class initialization probes `isAvailable()` on each discovered `ProfilerBackend`, which loads that backend's native library unless `-Djgdt.profiler.backends=none` is set.
