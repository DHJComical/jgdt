# jgdt-jfr

Pure-Java Multi-Release JAR bridge from `jgdt` graphics profiling to **JDK Flight Recorder (`jdk.jfr`)**, zero native libraries and zero runtime dependencies, with automatic `ServiceLoader` integration for `jgdt-profiler`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-jfr:0.1.0` |
| **Target Platforms** | All platforms (pure Java 8+ base; live `jdk.jfr` on Java 11+) |
| **Packaging** | Pure-Java Multi-Release JAR (Java 8 base + `META-INF/versions/11`) |
| **Automatic Module Name** | `net.morphismmc.jgdt.jfr` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-jfr:0.1.0")
}
```

## Core API & JFR Events

| Type / Method | Purpose |
| :--- | :--- |
| `Jfr.get()` / `Jfr.noOp()` | Returns the runtime `Jfr` instance (active on Java 11+ with JFR, no-op on Java 8–10) |
| `jfr.isAvailable()` / `jfr.isRecording()` | Checks whether `jdk.jfr` is available and whether any recording is actively running |
| `jfr.zone(name, argbColor)` / `JfrZoneScope` | Try-with-resources timed event (`jgdt.Zone`) |
| `jfr.mark(name, argbColor)` | Instantaneous marker event (`jgdt.Mark`) |
| `jfr.frameMark()` | Frame boundary event with monotonic `frameIndex` (`jgdt.Frame`) |
| `jfr.plot(name, double \| long)` | Numeric time-series sample (`jgdt.PlotDouble` / `jgdt.PlotLong`) |

### Emitted Event Types

All five events live under category `{"JGDT", "Graphics"}` with `@StackTrace(false)` by default so high-frequency render loops stay low-overhead when no recording is active (via cached `EventType.isEnabled()` checks):

- `jgdt.Zone` (`name`, `color`)
- `jgdt.Mark` (`name`, `color`)
- `jgdt.Frame` (`frameIndex`)
- `jgdt.PlotDouble` (`name`, `value`)
- `jgdt.PlotLong` (`name`, `value`)

## Usage

```java
Jfr jfr = Jfr.get();
try (JfrZoneScope frame = jfr.zone("MainRenderPass", 0xFF33AAFF)) {
    jfr.plot("DrawCalls", 128L);
    jfr.mark("ShadowMapReady");
    renderScene();
}
jfr.frameMark();
```

Capture live from any running JVM with `jcmd <pid> JFR.start name=render settings=profile filename=render.jfr` and open `render.jfr` in **JDK Mission Control** to correlate `JGDT / Graphics` zones directly alongside GC pauses, JIT compilations, safepoints, and heap allocations.

> [!TIP]
> Stack traces are disabled by default (`@StackTrace(false)`). To capture Java call stacks on `jgdt.Zone` or `jgdt.Mark` events without recompiling, enable `stackTrace="true"` for `jgdt.Zone` in your `.jfc` configuration or pass `-XX:StartFlightRecording:...`.
