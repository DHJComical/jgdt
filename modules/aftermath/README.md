# jgdt-aftermath

Zero-dependency, clean-room Java 8+ bindings for the **NVIDIA Nsight Aftermath SDK** (`GFSDK_Aftermath_Lib`) on Windows and Linux, with Java 25+ Panama FFM Multi-Release acceleration.

| Property | Value |
| :--- | :--- |
| **Maven Coordinate** | `net.morphismmc.jgdt:jgdt-aftermath:0.1.0` |
| **Target Platforms** | Windows, Linux (`x86_64`, `aarch64`); safe no-op on macOS |
| **Packaging** | Embedded Multi-Release JAR (Java 8 JNI + Java 25 FFM) |
| **Automatic Module Name** | `net.morphismmc.jgdt.aftermath` |

## Gradle Dependency

```kotlin
dependencies {
    implementation("net.morphismmc.jgdt:jgdt-aftermath:0.1.0")
}
```

## Architecture & Crash Safety

All four Nsight Aftermath crash callbacks (`gpuCrashDumpCb`, `shaderDebugInfoCb`, `descriptionCb`, `resolveMarkerCb`) execute purely inside the native C layer:
- Crash dumps (`*.nv-gpudmp`) and shader debug blobs (`*.nvdbg`) are written directly to `dumpDirectory`.
- Breadcrumb markers recorded via `aftermath.recordMarker(label)` live in a 4096-slot native C ring buffer and are resolved without attaching or calling back into the JVM during a GPU TDR.
- When the user provides `GFSDK_Aftermath_Lib.x64.dll` / `libGFSDK_Aftermath_Lib.x64.so` at runtime, `jgdt-aftermath` automatically negotiates compatible `GFSDK_Aftermath_Version` API revisions.

## Core API Overview

| Type / Method | Purpose |
| :--- | :--- |
| `Aftermath.attach()` / `load()` / `load(Path)` | Dynamically binds to `GFSDK_Aftermath_Lib` without compile-time SDK dependency |
| `enableGpuCrashDumps(...)` / `disableGpuCrashDumps()` | Enables GPU crash dump monitoring before device creation |
| `setApplicationInfo` / `addUserDescription` | Registers metadata embedded into generated `.nv-gpudmp` files |
| `recordMarker(String)` | Records a label in the native ring buffer and returns a 64-bit ID (e.g. for `vkCmdSetCheckpointNV`) |
| `getCrashDumpStatus()` / `waitForCrashDump(...)` | Queries or waits for asynchronous crash dump completion on `VK_ERROR_DEVICE_LOST` / TDR |
| `getLastDumpPath()` / `decodeFileToJson(Path)` | Retrieves the written `.nv-gpudmp` path and decodes it to JSON in-process |
| `dx12Initialize` / `dx12CreateContextHandle` / `setEventMarker` | Windows-only opaque-pointer D3D12 context & resource helpers (`NOT_AVAILABLE` on Linux; Vulkan uses `recordMarker` + `vkCmdSetCheckpointNV`) |

## Usage

```java
// Call BEFORE vkCreateInstance / D3D12CreateDevice
Aftermath aftermath = Aftermath.load();
if (aftermath.isAvailable()) {
    aftermath.setApplicationInfo("MyRenderer", "1.0.0");
    aftermath.enableGpuCrashDumps(Paths.get("crash-dumps"));
}

// Record breadcrumb markers in your command buffer loop
long markerId = aftermath.recordMarker("ShadowPass");
// e.g. pass markerId to vkCmdSetCheckpointNV or aftermath.setEventMarkerId(ctx, markerId)

// On VK_ERROR_DEVICE_LOST / DXGI_ERROR_DEVICE_REMOVED:
if (aftermath.waitForCrashDump(3000L) == CrashDumpStatus.FINISHED) {
    aftermath.getLastDumpPath().ifPresent(dump -> {
        // Decode directly to JSON or inspect in NVIDIA Nsight Graphics
        aftermath.decodeFileToJson(dump).ifPresent(System.err::println);
    });
}
```

## Configuration & Notes

| Property / Env | Description |
| :--- | :--- |
| `-Djgdt.aftermath.path=<path>` | Explicit path to `GFSDK_Aftermath_Lib.x64.dll` / `.so` or parent directory |
| `JGDT_AFTERMATH_PATH`, `AFTERMATH_PATH`, `NVSDK_AFTERMATH_DIR` | Environment variable fallbacks checked by `Aftermath.load()` |
| `-Djgdt.aftermath.apiVersion=<int\|hex>` | Override the `GFSDK_Aftermath_Version` enum value (e.g. `0x219`) instead of auto-negotiation |
| `-Djgdt.jni.path=<path>` | Override the bundled `jgdt_aftermath` bridge library |

> [!NOTE]
> `jgdt-aftermath` does not bundle NVIDIA's proprietary `GFSDK_Aftermath_Lib` runtime binary. Ship or point to `GFSDK_Aftermath_Lib.x64.dll` / `libGFSDK_Aftermath_Lib.x64.so` from the NVIDIA Nsight Aftermath SDK in environments where crash dump capture is desired; when absent, all calls degrade safely to a no-op (`isAvailable() == false`).
>
> For local development and testing, placing the extracted SDK under `.local-sdks/aftermath/` (gitignored) causes `:modules:aftermath:test` and `:samples:lwjgl3-vulkan:run` to auto-pass `-Djgdt.aftermath.path` automatically. `waitForCrashDump(...)` polls through `NOT_STARTED` and `UNKNOWN` until `FINISHED`, `COLLECTING_DATA_FAILED`, or timeout.
