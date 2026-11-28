# jgdt-itt

Java 8+ zero-dependency bindings for Intel Instrumentation and Tracing Technology (`ittapi` `v3.28.4`, statically linked `ittnotify_static.c`) for Intel VTune Profiler and Intel GPA.

Ships a `ProfilerBackend` provider auto-discovered by the optional `jgdt-profiler` aggregator via `ServiceLoader`.

## Usage

```java
Itt.setThreadName("RenderThread");
IttDomain domain = Itt.domain("MyEngine.Render");
try (IttFrameScope frame = domain.frame();
     IttTaskScope task = domain.task("ShadowPass")) {
    renderShadows();
}
```

Override collector library via `-Djgdt.itt.path=<path>` (`INTEL_LIBITTNOTIFY64`).
