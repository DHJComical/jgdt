## Summary

<!-- Describe what this PR changes and why. -->

Fixes #

## Affected Modules

- [ ] `renderdoc`
- [ ] `tracy`
- [ ] `nvtx`
- [ ] `itt`
- [ ] `pix`
- [ ] `signpost`
- [ ] `jfr`
- [ ] `aftermath`
- [ ] `profiler`
- [ ] `build-logic` / `native`
- [ ] `samples` / documentation / CI

## Checklist

- [ ] Changes to native bindings were made in `build-logic/.../bindings/specs/` and plain-C/C++ cores (`modules/<mod>/native/src/`), with no `<jni.h>` dependency in core sources and no edits to generated files.
- [ ] Java 8 (`--release 8`) compatibility and zero runtime transitive dependencies are preserved for `src/main/java` and `src/test/java`.
- [ ] `NoOp*` / graceful degradation paths still return safe defaults when tools are absent or unsupported.
- [ ] `./gradlew spotlessApply` and `./gradlew check` pass locally.
- [ ] Cross-platform / Java 8 JNI impact verified where applicable (`-Pjgdt.testJavaVersion=8`, `-Pjgdt.allTargets=true`).
