# jgdt-pix

Zero-dependency Java 8+ bindings for Microsoft `WinPixEventRuntime` (`1.0.240308001`) for [PIX on Windows](https://devblogs.microsoft.com/pix/download/), with dynamic resolution of `WinPixEventRuntime.dll`, `WinPixGpuCapturer.dll`, and `WinPixTimingCapturer.dll`, Java 25+ Panama FFM Multi-Release acceleration, and automatic `ServiceLoader` integration for `jgdt-profiler`.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-pix:0.1.0` |
| **Target Platforms** | Windows (`x86_64`, `aarch64`); safe no-op on Linux / macOS |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.pix` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-pix:0.1.0")
}
```

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Pix.attach()` | Passively binds to an already-loaded `WinPixEventRuntime.dll` |
| `Pix.load()` / `Pix.load(Path)` | Actively discovers and loads `WinPixEventRuntime.dll` |
| `Pix.loadGpuCapturer()` / `loadTimingCapturer()` | Load `WinPixGpuCapturer.dll` or `WinPixTimingCapturer.dll` for programmatic capture |
| `pix.event(...)` / `PixEventScope` | Try-with-resources PIX events (plus `beginEvent` / `endEvent`) |
| `pix.setMarker(...)` / `pix.reportCounter(...)` | Instantaneous timeline markers and float performance counters |
| `Pix.rgb(...)` / `Pix.argb(...)` / `Pix.colorIndex(...)` | 32-bit ARGB color builders and indexed PIX palette colors |
| `beginCapture` / `endCapture` / `gpuCaptureNextFrames` | Programmatic timing (`Pix.CAPTURE_TIMING`) and GPU (`Pix.CAPTURE_GPU`) captures |
| `pix.setTargetWindow(long)` | Bind an HWND for PIX GPU frame captures |

## Usage

```java
Pix pix = Pix.load(); // or Pix.attach()
if (pix.isAvailable()) {
    try (PixEventScope scope = pix.event(Pix.rgb(0, 180, 255), "MainPass")) {
        pix.reportCounter("Triangles", 125_000.0f);
        render();
    }
    pix.setMarker(Pix.colorIndex(2), "FrameEnd");
}
```

## Configuration & Notes

| Property / Env | Description |
| :--- | :--- |
| `-Djgdt.pix.path=<path>` | Explicit path to `WinPixEventRuntime.dll` or its parent directory |
| `JGDT_PIX_PATH`, `PIX_PATH` | Environment variable fallbacks checked by `Pix.load()` |
| `-Djgdt.jni.path=<path>` | Override the bundled `jgdt_pix` bridge DLL |

> [!NOTE]
> On non-Windows platforms or when `WinPixEventRuntime.dll` is absent, `Pix.attach()` and `Pix.load()` return a zero-overhead `NoOp` singleton (`isAvailable() == false`) without throwing `UnsatisfiedLinkError`.
