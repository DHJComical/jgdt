# jgdt-pix

Java 8+ zero-dependency bindings for Microsoft `WinPixEventRuntime` (Windows `x86_64` / `aarch64`), dynamically resolving `WinPixEventRuntime.dll` and `WinPixGpuCapturer.dll` / `WinPixTimingCapturer.dll` with zero static DLL dependency.

Ships a `ProfilerBackend` provider auto-discovered by the optional `jgdt-profiler` aggregator via `ServiceLoader`.

## Usage

```java
Pix pix = Pix.load(); // or Pix.attach()
if (pix.isAvailable()) {
    try (PixEventScope scope = pix.event(Pix.rgb(0, 180, 255), "MainPass")) {
        pix.reportCounter("Triangles", 125000.0f);
        render();
    }
}
```

Override runtime library path via `-Djgdt.pix.path=<path>` (`JGDT_PIX_PATH` / `PIX_PATH`). On non-Windows platforms or when PIX is absent, `Pix.attach()` and `Pix.load()` return a no-op singleton.
