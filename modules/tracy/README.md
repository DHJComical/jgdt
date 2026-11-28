# jgdt-tracy

Java 8+ zero-dependency bindings for Tracy Profiler (`v0.15.0`, module version `0.15.0-0.1.0`), packaged with platform classifier JARs.

## Features

- **CPU Zones**: `Tracy.zone(...)` (`ZoneScope`), `Tracy.sourceLocation(...)` caching, and zero-allocation `Tracy.zoneBeginRaw` / `zoneEndRaw`
- **Pre-interned Handles**: `TracyPlot`, `TracyMemoryPool`, and `TracyFrameMark` (zero per-call C++ string lookup/lock overhead)
- **Frame Thumbnails**: `Tracy.frameImage(...)` (`ByteBuffer`, `byte[]`, or native address)
- **Logging & Locks**: 6-level `MessageSeverity`, `TracyLock`, `TracySharedLock` (read/write), and `TracyGpuContext`
- **Profiler Backend**: ships a `ProfilerBackend` provider auto-discovered by the optional `jgdt-profiler` aggregator via `ServiceLoader`

## Usage

```java
Tracy.setThreadName("RenderThread");
TracyPlot drawCalls = Tracy.createPlot("DrawCalls", PlotFormat.NUMBER, true, false, 0x33AAFF);
TracyMemoryPool stagingPool = Tracy.createMemoryPool("VkStaging");
SourceLocation frameLoc = Tracy.sourceLocation("RenderFrame", "render", "Renderer.java", 42, 0x33AAFF);

try (ZoneScope zone = Tracy.zone(frameLoc)) {
    zone.text("pass=opaque");
    drawCalls.set(128L);
    render();
}
Tracy.frameMark();
```
