import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.bindings.InArr
import net.morphismmc.jgdt.buildlogic.bindings.InBuf
import net.morphismmc.jgdt.buildlogic.bindings.OutArr
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode

plugins {
    id("jgdt.zig-jni")
    id("jgdt.publish")
}

base.archivesName.set("jgdt-tracy")
description = "Zero-dependency Java 8+ bindings for the Tracy Profiler"

jgdtNative {
    zigModule.set("tracy")
    libraryName.set("jgdt_tracy")
    nativePackage.set("net.morphismmc.jgdt.tracy")
    targets.set(
        setOf(
            NativeTarget.WINDOWS_X86_64,
            NativeTarget.WINDOWS_AARCH64,
            NativeTarget.LINUX_X86_64,
            NativeTarget.LINUX_AARCH64,
            NativeTarget.MACOS_X86_64,
            NativeTarget.MACOS_AARCH64,
        )
    )
    packagingMode.set(PackagingMode.CLASSIFIER)

    bindings {
        nativesClass = "TracyNatives"

        // Scratch buffer handed to Tracy.zoneBegin; both class bodies need it.
        val zoneCtxScratch = """
            static final ThreadLocal<long[]> ZONE_CTX_SCRATCH = new ThreadLocal<long[]>() {
                @Override
                protected long[] initialValue() {
                    return new long[2];
                }
            };
        """.trimIndent()
        javaPrelude = zoneCtxScratch
        ffmPrelude = zoneCtxScratch

        fn("nativeIsConnected") {
            c = "jgdt_tracy_is_connected"
            returns = BindReturn.BOOL
            critical = true
        }
        fn("nativeGetTime") {
            c = "jgdt_tracy_get_time"
            returns = BindReturn.I64
            critical = true
        }
        fn("nativeInternString") {
            c = "jgdt_tracy_intern_string_utf8"
            returns = BindReturn.U64
            param("value", BindType.UTF8, nullable = true)
        }
        fn("nativeAllocSourceLocation") {
            c = "jgdt_tracy_alloc_source_location_utf8"
            returns = BindReturn.U64
            param("name", BindType.UTF8, nullable = true)
            param("function", BindType.UTF8, nullable = true)
            param("file", BindType.UTF8, nullable = true)
            param("line", BindType.I32)
            param("color", BindType.I32)
        }
        fn("nativeZoneBeginRaw") {
            c = "jgdt_tracy_zone_begin_raw"
            returns = BindReturn.U64
            param("srcLocPtr", BindType.HANDLE)
        }
        fn("nativeZoneEndRaw") {
            c = "jgdt_tracy_zone_end_raw"
            param("token", BindType.HANDLE)
        }
        fn("nativeZoneBegin") {
            c = "jgdt_tracy_zone_begin"
            param("srcLocPtr", BindType.HANDLE)
            param("active", BindType.BOOL)
            param("outCtx2", BindType.U64_ARR, marshal = OutArr(2))
        }
        fn("nativeZoneEnd") {
            c = "jgdt_tracy_zone_end"
            param("id", BindType.I32)
            param("active", BindType.BOOL)
            param("connectionId", BindType.U64)
        }
        fn("nativeZoneText") {
            c = "jgdt_tracy_zone_text"
            param("id", BindType.I32)
            param("active", BindType.BOOL)
            param("connectionId", BindType.U64)
            param("text", BindType.UTF8, nullable = true)
        }
        fn("nativeZoneName") {
            c = "jgdt_tracy_zone_name"
            param("id", BindType.I32)
            param("active", BindType.BOOL)
            param("connectionId", BindType.U64)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeZoneColor") {
            c = "jgdt_tracy_zone_color"
            param("id", BindType.I32)
            param("active", BindType.BOOL)
            param("connectionId", BindType.U64)
            param("color", BindType.I32)
        }
        fn("nativeZoneValue") {
            c = "jgdt_tracy_zone_value"
            param("id", BindType.I32)
            param("active", BindType.BOOL)
            param("connectionId", BindType.U64)
            param("value", BindType.U64)
        }
        fn("nativeFrameMark") {
            c = "jgdt_tracy_frame_mark_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeFrameMarkPtr") {
            c = "jgdt_tracy_frame_mark_ptr"
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeFrameMarkStart") {
            c = "jgdt_tracy_frame_mark_start_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeFrameMarkStartPtr") {
            c = "jgdt_tracy_frame_mark_start_ptr"
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeFrameMarkEnd") {
            c = "jgdt_tracy_frame_mark_end_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeFrameMarkEndPtr") {
            c = "jgdt_tracy_frame_mark_end_ptr"
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeFrameImagePtr") {
            c = "jgdt_tracy_frame_image_ptr"
            param("ptr", BindType.HANDLE)
            param("width", BindType.I32)
            param("height", BindType.I32)
            param("offset", BindType.I32)
            param("flip", BindType.BOOL)
        }
        fn("nativeFrameImageBuffer") {
            c = "jgdt_tracy_frame_image_ptr"
            param(
                "directBuf", BindType.DIRECT_BUF,
                marshal = InBuf(minCap = "width * height * 4", guard = "width <= 0 || height <= 0"),
            )
            param("width", BindType.I32)
            param("height", BindType.I32)
            param("offset", BindType.I32)
            param("flip", BindType.BOOL)
        }
        fn("nativeFrameImageBytes") {
            c = "jgdt_tracy_frame_image_ptr"
            param(
                "rgbaBytes", BindType.U8_ARR,
                marshal = InArr(
                    addressAsU64 = true,
                    minLen = "width * height * 4",
                    guard = "width <= 0 || height <= 0",
                ),
            )
            param("width", BindType.I32)
            param("height", BindType.I32)
            param("offset", BindType.I32)
            param("flip", BindType.BOOL)
        }
        fn("nativePlotDouble") {
            c = "jgdt_tracy_plot_double_utf8"
            param("name", BindType.UTF8, nullable = true)
            param("value", BindType.F64)
        }
        fn("nativePlotDoublePtr") {
            c = "jgdt_tracy_plot_double_ptr"
            param("namePtr", BindType.HANDLE)
            param("value", BindType.F64)
        }
        fn("nativePlotFloat") {
            c = "jgdt_tracy_plot_float_utf8"
            param("name", BindType.UTF8, nullable = true)
            param("value", BindType.F32)
        }
        fn("nativePlotFloatPtr") {
            c = "jgdt_tracy_plot_float_ptr"
            param("namePtr", BindType.HANDLE)
            param("value", BindType.F32)
        }
        fn("nativePlotLong") {
            c = "jgdt_tracy_plot_long_utf8"
            param("name", BindType.UTF8, nullable = true)
            param("value", BindType.I64)
        }
        fn("nativePlotLongPtr") {
            c = "jgdt_tracy_plot_long_ptr"
            param("namePtr", BindType.HANDLE)
            param("value", BindType.I64)
        }
        fn("nativePlotConfig") {
            c = "jgdt_tracy_plot_config_utf8"
            param("name", BindType.UTF8, nullable = true)
            param("format", BindType.I32)
            param("step", BindType.BOOL)
            param("fill", BindType.BOOL)
            param("color", BindType.I32)
        }
        fn("nativePlotConfigPtr") {
            c = "jgdt_tracy_plot_config_ptr"
            param("namePtr", BindType.HANDLE)
            param("format", BindType.I32)
            param("step", BindType.BOOL)
            param("fill", BindType.BOOL)
            param("color", BindType.I32)
        }
        fn("nativeMessage") {
            c = "jgdt_tracy_message_utf8"
            param("text", BindType.UTF8, nullable = true)
            param("color", BindType.I32)
        }
        fn("nativeMessageSeverity") {
            c = "jgdt_tracy_message_severity_utf8"
            param("severity", BindType.I32)
            param("text", BindType.UTF8, nullable = true)
            param("color", BindType.I32)
        }
        fn("nativeAppInfo") {
            c = "jgdt_tracy_app_info_utf8"
            param("text", BindType.UTF8, nullable = true)
        }
        fn("nativeSetThreadName") {
            c = "jgdt_tracy_set_thread_name_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeFiberEnter") {
            c = "jgdt_tracy_fiber_enter_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeFiberLeave") {
            c = "jgdt_tracy_fiber_leave"
        }
        fn("nativeMemoryAlloc") {
            c = "jgdt_tracy_memory_alloc"
            param("ptr", BindType.HANDLE)
            param("size", BindType.I64)
        }
        fn("nativeMemoryFree") {
            c = "jgdt_tracy_memory_free"
            param("ptr", BindType.HANDLE)
        }
        fn("nativeMemoryAllocNamed") {
            c = "jgdt_tracy_memory_alloc_named_utf8"
            param("ptr", BindType.HANDLE)
            param("size", BindType.I64)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeMemoryAllocNamedPtr") {
            c = "jgdt_tracy_memory_alloc_named_ptr"
            param("ptr", BindType.HANDLE)
            param("size", BindType.U64)
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeMemoryFreeNamed") {
            c = "jgdt_tracy_memory_free_named_utf8"
            param("ptr", BindType.HANDLE)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeMemoryFreeNamedPtr") {
            c = "jgdt_tracy_memory_free_named_ptr"
            param("ptr", BindType.HANDLE)
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeMemoryDiscard") {
            c = "jgdt_tracy_memory_discard_utf8"
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeMemoryDiscardPtr") {
            c = "jgdt_tracy_memory_discard_ptr"
            param("namePtr", BindType.HANDLE)
        }
        fn("nativeLockAnnounce") {
            c = "jgdt_tracy_lock_announce"
            returns = BindReturn.U64
            param("srcLocPtr", BindType.HANDLE)
        }
        fn("nativeLockTerminate") {
            c = "jgdt_tracy_lock_terminate"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeLockBeforeLock") {
            c = "jgdt_tracy_lock_before_lock"
            returns = BindReturn.BOOL
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeLockAfterLock") {
            c = "jgdt_tracy_lock_after_lock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeLockBeforeUnlock") {
            c = "jgdt_tracy_lock_before_unlock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeLockAfterTryLock") {
            c = "jgdt_tracy_lock_after_try_lock"
            param("lockPtr", BindType.HANDLE)
            param("acquired", BindType.BOOL)
        }
        fn("nativeLockCustomName") {
            c = "jgdt_tracy_lock_custom_name"
            param("lockPtr", BindType.HANDLE)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeSharedLockAnnounce") {
            c = "jgdt_tracy_shared_lock_announce"
            returns = BindReturn.U64
            param("srcLocPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockTerminate") {
            c = "jgdt_tracy_shared_lock_terminate"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockBeforeLock") {
            c = "jgdt_tracy_shared_lock_before_lock"
            returns = BindReturn.BOOL
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockAfterLock") {
            c = "jgdt_tracy_shared_lock_after_lock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockBeforeUnlock") {
            c = "jgdt_tracy_shared_lock_before_unlock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockAfterTryLock") {
            c = "jgdt_tracy_shared_lock_after_try_lock"
            param("lockPtr", BindType.HANDLE)
            param("acquired", BindType.BOOL)
        }
        fn("nativeSharedLockBeforeSharedLock") {
            c = "jgdt_tracy_shared_lock_before_shared_lock"
            returns = BindReturn.BOOL
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockAfterSharedLock") {
            c = "jgdt_tracy_shared_lock_after_shared_lock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockBeforeSharedUnlock") {
            c = "jgdt_tracy_shared_lock_before_shared_unlock"
            param("lockPtr", BindType.HANDLE)
        }
        fn("nativeSharedLockAfterTrySharedLock") {
            c = "jgdt_tracy_shared_lock_after_try_shared_lock"
            param("lockPtr", BindType.HANDLE)
            param("acquired", BindType.BOOL)
        }
        fn("nativeSharedLockCustomName") {
            c = "jgdt_tracy_shared_lock_custom_name"
            param("lockPtr", BindType.HANDLE)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeGpuNewContext") {
            c = "jgdt_tracy_gpu_new_context"
            param("gpuTime", BindType.I64)
            param("period", BindType.F32)
            param("contextId", BindType.U8)
            param("flags", BindType.U8)
            param("type", BindType.U8)
        }
        fn("nativeGpuContextName") {
            c = "jgdt_tracy_gpu_context_name"
            param("contextId", BindType.U8)
            param("name", BindType.UTF8, nullable = true)
        }
        fn("nativeGpuZoneBegin") {
            c = "jgdt_tracy_gpu_zone_begin"
            param("srcLocPtr", BindType.HANDLE)
            param("queryId", BindType.I16)
            param("contextId", BindType.U8)
        }
        fn("nativeGpuZoneEnd") {
            c = "jgdt_tracy_gpu_zone_end"
            param("queryId", BindType.I16)
            param("contextId", BindType.U8)
        }
        fn("nativeGpuTime") {
            c = "jgdt_tracy_gpu_time"
            param("gpuTime", BindType.I64)
            param("queryId", BindType.I16)
            param("contextId", BindType.U8)
        }
        fn("nativeGpuCalibration") {
            c = "jgdt_tracy_gpu_calibration"
            param("gpuTime", BindType.I64)
            param("cpuDelta", BindType.I64)
            param("contextId", BindType.U8)
        }
        fn("nativeGpuTimeSync") {
            c = "jgdt_tracy_gpu_time_sync"
            param("gpuTime", BindType.I64)
            param("contextId", BindType.U8)
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "net.morphismmc.jgdt.tracy")
    }
}

dependencies {
    compileOnly(project(":modules:profiler"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
