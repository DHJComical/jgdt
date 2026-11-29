# jgdt-signpost

Zero-dependency Java 8+ bindings for Apple `os_signpost` / `os_log` on macOS, integrating directly with **Xcode Instruments** (*Points of Interest* and *Metal System Trace*), with Java 25+ Panama FFM Multi-Release acceleration and automatic `ServiceLoader` integration for `jgdt-profiler`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-signpost:0.1.0` |
| **Target Platforms** | macOS (`x86_64`, `aarch64`); safe no-op on Windows / Linux |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.signpost` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-signpost:0.1.0")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Signpost.defaultLog()` | Returns the shared default log (`PointsOfInterest` by default) |
| `Signpost.create(subsystem, category)` | Creates an owned `os_log_t` handle (release via `close()`) |
| `Signpost.pointsOfInterest(subsystem)` | Creates an owned log targeting Instruments' `PointsOfInterest` track |
| `signpost.interval(message)` / `SignpostIntervalScope` | Try-with-resources signpost interval with auto-generated unique ID |
| `signpost.beginInterval` / `endInterval` | Manual interval begin/end using `generateId()`, `makeId(ptr)`, or `EXCLUSIVE_ID` |
| `signpost.emitEvent(...)` / `frameMark()` / `plot(...)` | Instantaneous signpost events, frame markers, and numeric plots |
| `signpost.isEnabled()` | Fast `os_signpost_enabled` check before emitting payloads |

## Usage

```java
Signpost signpost = Signpost.defaultLog();
if (signpost.isAvailable()) {
    try (SignpostIntervalScope scope = signpost.interval("ShadowPass")) {
        signpost.plot("DrawCalls", 128L);
        renderShadows();
    }
    signpost.emitEvent("FrameSubmitted");
    signpost.frameMark();
}
```

## Configuration & Notes

| Property | Default | Description |
| :--- | :--- | :--- |
| `-Djgdt.signpost.subsystem=<id>` | `net.morphismmc.jgdt` | Subsystem passed to `os_log_create` for `Signpost.defaultLog()` |
| `-Djgdt.signpost.category=<cat>` | `PointsOfInterest` | Category passed to `os_log_create` (`PointsOfInterest` appears in Instruments automatically) |
| `-Djgdt.jni.path=<path>` | — | Override the bundled `libjgdt_signpost.dylib` |

> [!NOTE]
> On Windows and Linux, `Signpost.defaultLog()` and `Signpost.create(...)` return a zero-overhead `NoOp` singleton (`isAvailable() == false`) without throwing `UnsatisfiedLinkError`.
