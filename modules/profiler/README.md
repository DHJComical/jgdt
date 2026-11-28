# jgdt-profiler

Optional unified profiling facade and zero-dependency JVM telemetry monitor for `jgdt`.

- **Zero runtime transitive dependencies**: pure Java; backends are provided by the jgdt modules themselves and auto-discovered via `ServiceLoader` at startup — whichever of `jgdt-tracy`, `jgdt-nvtx`, `jgdt-itt`, and `jgdt-pix` are present on your application's runtime classpath are picked up automatically.
- **Selectable backends**: `-Djgdt.profiler.backends=auto|none|tracy,nvtx,itt,pix`.
- **Executor instrumentation**: `TracingExecutor.wrap(anyExecutor, "TaskName")` instruments every submitted task across all active backends.
- **Custom SPI**: Register any custom `ProfilerBackend` via `Profiler.registerBackend(...)`.

## Usage

```java
Profiler.setThreadName("RenderThread");

ExecutorService pool = Executors.newFixedThreadPool(4);
Executor tracedPool = TracingExecutor.wrap(pool, "AsyncWorkerTask", 0xFFAA33);
tracedPool.execute(() -> processFrame());

try (JvmMetricsMonitor jvm = new JvmMetricsMonitor().start(250L)) {
    try (ProfileScope frame = Profiler.zone("RenderFrame", 0xFF33AAFF)) {
        Profiler.plot("DrawCalls", 128L);
        render();
    }
    Profiler.frameMark();
}
```
