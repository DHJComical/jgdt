<div align="center">

# Java Graphics Debugging Toolkit

**Zero-dependency Java 8+ bindings for graphics debugging and performance profiling tools**
compatible with **LWJGL 2** · **LWJGL 3** · **JOGL** · custom rendering pipelines

[![CI](https://github.com/morphismx/jgdt/actions/workflows/ci.yml/badge.svg)](https://github.com/morphismx/jgdt/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-8%2B-ED8B00?logo=openjdk&logoColor=white)](https://adoptium.net/)
![Platforms](https://img.shields.io/badge/Platforms-Windows%2C_Linux%2C_macOS-lightgrey)

[Modules](#modules) ·
[Gradle](#gradle-dependencies) ·
[Building](#building-from-source) ·
[Samples](#samples) ·
[License](#license)

</div>

## Modules

| Module | Artifact | Version | Upstream | Target Platforms | Packaging |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [renderdoc](modules/renderdoc/README.md) | `net.morphismmc.jgdt:jgdt-renderdoc` | `0.1.0` | `renderdoc_app.h` (API 1.0–1.7) | Windows / Linux (`x86_64`, `aarch64`) | Embedded MR-JAR (`< 100 KB`) |
| [tracy](modules/tracy/README.md) | `net.morphismmc.jgdt:jgdt-tracy` | `0.15.0-0.1.0` | Tracy `v0.15.0` | Windows / Linux / macOS (`x86_64`, `aarch64`) | MR-JAR + `natives-<os>-<arch>` Classifiers |
| [nvtx](modules/nvtx/README.md) | `net.morphismmc.jgdt:jgdt-nvtx` | `0.1.0` | NVIDIA NVTX3 `v3.7.0` | Windows / Linux (`x86_64`, `aarch64`) | Embedded MR-JAR (`< 100 KB`) |
| [itt](modules/itt/README.md) | `net.morphismmc.jgdt:jgdt-itt` | `0.1.0` | Intel ITTAPI `v3.28.4` | Windows / Linux / macOS (`x86_64`, `aarch64`) | Embedded MR-JAR |
| [pix](modules/pix/README.md) | `net.morphismmc.jgdt:jgdt-pix` | `0.1.0` | WinPixEventRuntime `1.0.240308001` | Windows (`x86_64`, `aarch64`) | Embedded MR-JAR (`< 100 KB`) |
| [profiler](modules/profiler/README.md) | `net.morphismmc.jgdt:jgdt-profiler` | `0.1.0` | Optional aggregator (ServiceLoader backends) + JVM telemetry | Pure Java 8+ (all) | Pure Java JAR (zero runtime deps) |

All modules share these guarantees:

- **Zero runtime transitive dependencies**, targeting Java 8+ (`--release 8`).
- **Java 25+ Multi-Release Panama FFM**: every module ships a complete `META-INF/versions/25` variant of its natives class that loads the library via `SymbolLookup.libraryLookup` and calls every entry point through `Linker.Option.critical(false)` downcalls — no JNI is used at all on JDK 25+, while Java 8 compatibility is preserved.
- **Content-hashed native extraction** to `${java.io.tmpdir}/jgdt/<lib>-<sha256>/`, avoiding Windows multi-process DLL locks.
- **Graceful NoOp degradation** on unsupported OSes or when no profiler/debugger is attached (never throws `UnsatisfiedLinkError`).
- **JNI override**: `-Djgdt.jni.path=<path>` overrides the bundled JNI binary for any module.

## Gradle Dependencies

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-renderdoc:0.1.0")
    implementation("net.morphismmc.jgdt:jgdt-nvtx:0.1.0")
    implementation("net.morphismmc.jgdt:jgdt-itt:0.1.0")
    implementation("net.morphismmc.jgdt:jgdt-pix:0.1.0")
    implementation("net.morphismmc.jgdt:jgdt-profiler:0.1.0") // optional unified facade

    // Tracy uses classifier JARs for its heavier C++ client
    implementation("net.morphismmc.jgdt:jgdt-tracy:0.15.0-0.1.0")
    runtimeOnly("net.morphismmc.jgdt:jgdt-tracy:0.15.0-0.1.0:natives-windows-x86_64")
}
```

## Building from Source

The Gradle build automatically downloads, SHA-256 verifies, and caches Zig `0.17.1` for reproducible cross-compilation:

```bash
# Build host platform natives and run all tests
./gradlew build

# Cross-compile every target across all modules
./gradlew build -Pjgdt.allTargets=true

# Publish all modules to local Maven repository
./gradlew publishToMavenLocal -Pjgdt.allTargets=true
```

## Samples

- **`samples/lwjgl2-opengl`**: Java 8 + LWJGL 2.9.3 with **explicit OpenGL 3.2 Core Profile** (`new ContextAttribs(3, 2).withForwardCompatible(true).withProfileCore(true)`). RenderDoc requires OpenGL 3.2+ Core Profile on LWJGL 2, and LWJGL 2 natives require a Java 8 runtime:
  ```bash
  ./gradlew :samples:lwjgl2-opengl:run -Pjgdt.sampleJavaHome=/path/to/jdk8
  ```
- **`samples/lwjgl3-vulkan`**: LWJGL 3.3.6 demonstrating `RenderDoc.enableVulkanImplicitLayer()` before `vkCreateInstance`, multithreaded `Tracy` zones/plots/memory tracking, and `Nvtx` colored ranges:
  ```bash
  ./gradlew :samples:lwjgl3-vulkan:run --args="--headless-verify"
  ```

## License

Licensed under the [Apache License, Version 2.0](LICENSE). See [NOTICE](NOTICE) for upstream third-party headers and licenses.
