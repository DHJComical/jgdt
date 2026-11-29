# Contributing to jgdt

Thank you for contributing to **jgdt** (Java Graphics Debugging Toolkit)! This guide covers local toolchain setup, architecture invariants, binding development, formatting, and the release workflow.

## Prerequisites & Toolchains

- **JDK 25 (required to build)**: `JgdtJavaLibraryPlugin` binds `compileJava25` (and `compileJava11` when `src/main/java11` exists) to Java 25 via Gradle's `JavaToolchainService` to compile `META-INF/versions/25` Panama FFM and `META-INF/versions/11` MRJAR classes, while `main` and `test` target `--release 8`.
- **JDK 8 (optional, recommended for full verification)**: Required to run the Java 8 JNI-only test suite (`-Pjgdt.testJavaVersion=8`) and to execute `:samples:lwjgl2-opengl:run` (`-Pjgdt.sampleJavaHome=/path/to/jdk8`).
- **Zig `0.17.1` (auto-managed)**: `ZigToolchainService` automatically downloads, SHA-256 verifies, and caches Zig under `$GRADLE_USER_HOME/caches/jgdt-zig`.
  - Override with `-Pjgdt.zigExecutable=<path>` or `JGDT_ZIG_EXECUTABLE`.
  - Pre-fetch all lazy upstream C/C++ packages (`native/build.zig.zon`) for offline builds via `./gradlew fetchAllNativeDeps`.

## Repository Layout

| Path | Purpose |
| :--- | :--- |
| `build-logic/conventions/` | Gradle convention plugins and the declarative `BindingSpecs` code generator |
| `native/` | Shared `build.zig`, `build.zig.zon`, and common plain-C/JNI headers (`jgdt_export.h`, `jgdt_jni.h`) |
| `shared-native-loader/` | `NativeLoader.java.template` expanded into each native module |
| `modules/<mod>/` | Native-backed MR-JARs (`renderdoc`, `tracy`, `nvtx`, `itt`, `pix`, `signpost`, `aftermath`), pure-Java 8/11 MR-JAR (`jfr`), and pure-Java `profiler` |
| `samples/` | Runnable integration samples (`lwjgl2-opengl`, `lwjgl3-vulkan`) |

## Adding or Modifying a Native Binding

Never hand-write JNI boilerplate or Panama FFM downcalls. Every native module's transport boundary is generated from a single source of truth:

1. **Declare the binding spec**: Add or update the `fn(...)` entry in `build-logic/conventions/src/main/kotlin/net/morphismmc/jgdt/buildlogic/bindings/specs/<Mod>Bindings.kt` (registered in `BindingSpecs.kt`).
   - Use `CallMode.CRITICAL` (`Linker.Option.critical(false)`) only for non-blocking leaf calls with `ScalarType` parameters and a `ScalarReturn`.
   - Use `CallMode.CRITICAL_HEAP` (`Linker.Option.critical(true)`) only for non-blocking leaf calls using `ScalarType`, `InSpan`, or `OutSpan` parameters and a `ScalarReturn`.
   - Use `CallMode.STANDARD` for any function performing I/O, large allocations, or lock acquisition (including Tracy functions taking `m_serialLock` under `-DTRACY_FIBERS`).
   - Functions returning `ScalarReturn.I32` or `U32` (where `0` can mean `S_OK`/success) must mark all `StringParam`, `InSpan`, and `OutSpan` parameters `nullable = true` without `stackMax`.
   - Choose `utf8`, `utf16`, or `osPath` for inputs, and `BorrowedUtf8` (static/library-owned) or `OwnedUtf8(freeSymbol)` (freed after copy) for returned C strings.
2. **Implement the plain-C/C++ core**: Add the matching `JGDT_EXPORT` function in `modules/<mod>/native/src/jgdt_<mod>.c` (or `.cpp` for `tracy`), including `"jgdt_<mod>.h"` and `"jgdt_export.h"`.
   - Never include `<jni.h>` in handwritten native core files.
   - If adding source files, compiler flags, or system libraries, update `specs` in `native/build.zig`. When adding or upgrading upstream SDKs in `native/build.zig.zon`, use `.zip` archives (not `.tar.gz`, for Windows symlink portability) via `zig fetch --save=<dep_name> <url>`.
3. **Expose the Java 8+ API**: Update the public API in `modules/<mod>/src/main/java/...` and the module's `NoOp*` fallback so unsupported OSes or unattached tools never throw `UnsatisfiedLinkError`. Keep `src/main/java` and `src/test/java` strictly compatible with Java 8 (`--release 8`), with zero runtime transitive dependencies; place Java 11+ pure-Java MRJAR overrides (such as `jfr`) in `src/main/java11`.
4. **Add tests**: Add unit/integration coverage in `modules/<mod>/src/test/java/...`, and update `build-logic/conventions/src/test/kotlin/net/morphismmc/jgdt/buildlogic/bindings/BindingsGeneratorTest.kt` if codegen behavior changed.

## Formatting & Pre-PR Verification

Per `.editorconfig`, Java and Kotlin files use 4-space indentation; all other files use 2-space indentation, UTF-8, and LF line endings (except `.bat`).

Run these checks before opening a pull request:

```bash
# Format Java sources (Spotless + openjavaformat)
./gradlew spotlessApply

# Run codegen tests, host native compilation, Spotless check, and module tests
./gradlew check

# Verify the Java 8 JNI runtime path (requires a JDK 8 installation)
./gradlew test -Pjgdt.testJavaVersion=8

# Cross-compile all configured targets across all modules
./gradlew build -Pjgdt.allTargets=true

# Run headless Vulkan + RenderDoc + Tracy + NVTX + JFR + Aftermath integration verification
./gradlew :samples:lwjgl3-vulkan:run --args="--headless-verify"
```

## Pull Requests & Commits

- Keep changes focused and scoped to the task; never edit generated files under `build/generated/`.
- Use clear, descriptive commit messages (e.g. Conventional Commits such as `feat(tracy): ...`, `fix(renderdoc): ...`, `docs(readme): ...`).

## Release Process

Each module versions and releases independently via tag pushes formatted as `<module>/v<version>` (for example `renderdoc/v0.1.0` or `tracy/v0.15.0-0.1.0`), matching `modules/<module>/gradle.properties`. `.github/workflows/release.yml` validates the tag version, builds with `-Pjgdt.allTargets=true`, verifies PGP signatures, publishes to Maven when configured, and attaches JARs to a GitHub Release.
