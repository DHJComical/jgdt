# jgdt-nvtx

Java 8+ zero-dependency bindings for NVIDIA NVTX3 (`v3.7.0`) for NVIDIA Nsight Systems timeline ranges, instant marks, domains, registered strings, and ARGB colors.

Ships a `ProfilerBackend` provider auto-discovered by the optional `jgdt-profiler` aggregator via `ServiceLoader`.

## Usage

```java
try (NvtxDomain domain = Nvtx.domain("Renderer")) {
    domain.nameCategory(1, "Geometry");
    NvtxStringHandle drawLabel = domain.registerString("DrawScene");
    try (NvtxRange range = domain.range(drawLabel, NvtxColors.GREEN, 1)) {
        drawScene();
    }
    domain.mark("FrameSubmitted", NvtxColors.CYAN, 1);
}
```

Override injection library via `-Djgdt.nvtx.path=<path>` (`NVTX_INJECTION64_PATH`).
