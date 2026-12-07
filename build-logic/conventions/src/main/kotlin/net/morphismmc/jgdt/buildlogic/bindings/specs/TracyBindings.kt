package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.ArrayElem
import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.CallMode
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun tracyBindingsSpec(): BindingsModel = bindingsSpec("TracyNatives") {
    headerDoc = """
        Plain-C ABI for jgdt_tracy: consumed by the Java 25+ Panama FFM fast path
        and by the thin JNI shell in jgdt_tracy_jni.c. No JNI types appear here.

        *_utf8 entry points intern their string argument internally (Tracy retains
        the pointer for the lifetime of the profiler session), so transient
        marshalling memory can be released immediately after the call.
    """.trimIndent()

    fn("nativeIsConnected", "jgdt_tracy_is_connected") {
        returns = ScalarReturn.BOOL
        callMode = CallMode.CRITICAL
    }
    fn("nativeConnectionId", "jgdt_tracy_connection_id") {
        returns = ScalarReturn.U64
        callMode = CallMode.CRITICAL
    }
    fn("nativeGetTime", "jgdt_tracy_get_time") {
        returns = ScalarReturn.I64
        callMode = CallMode.CRITICAL
    }
    fn("nativeInternString", "jgdt_tracy_intern_string_utf8") {
        returns = ScalarReturn.U64
        utf8("value", nullable = true)
    }
    fn("nativeAllocSourceLocation", "jgdt_tracy_alloc_source_location_utf8") {
        returns = ScalarReturn.U64
        utf8("name", nullable = true)
        utf8("function", nullable = true)
        utf8("file", nullable = true)
        scalar("line", ScalarType.I32)
        scalar("color", ScalarType.I32)
    }
    // Hot zone/plot/gpu leaf functions use CallMode.CRITICAL under -DTRACY_ON_DEMAND:
    // disconnected calls return via atomic check without locking; when connected under
    // -DTRACY_FIBERS, zone ops still take Tracy's m_serialLock via QueueSerial().
    fn("nativeZoneBeginRaw", "jgdt_tracy_zone_begin_raw") {
        returns = ScalarReturn.U64
        callMode = CallMode.CRITICAL
        scalar("srcLocPtr", ScalarType.HANDLE)
    }
    fn("nativeZoneEndRaw", "jgdt_tracy_zone_end_raw") {
        callMode = CallMode.CRITICAL
        scalar("token", ScalarType.HANDLE)
    }
    // Keep STANDARD: acquires m_serialLock under -DTRACY_FIBERS and Tracy.zone() already
    // allocates ZoneScope (zero-alloc callers use nativeZoneBeginRaw).
    fn("nativeZoneBegin", "jgdt_tracy_zone_begin") {
        scalar("srcLocPtr", ScalarType.HANDLE)
        scalar("active", ScalarType.BOOL)
        outSpan("outCtx2", ArrayElem.U64, fixedLen = 2)
    }
    fn("nativeZoneEnd", "jgdt_tracy_zone_end") {
        callMode = CallMode.CRITICAL
        scalar("id", ScalarType.I32)
        scalar("active", ScalarType.BOOL)
        scalar("connectionId", ScalarType.U64)
    }
    fn("nativeZoneText", "jgdt_tracy_zone_text") {
        scalar("id", ScalarType.I32)
        scalar("active", ScalarType.BOOL)
        scalar("connectionId", ScalarType.U64)
        utf8("text", nullable = true)
    }
    fn("nativeZoneName", "jgdt_tracy_zone_name") {
        scalar("id", ScalarType.I32)
        scalar("active", ScalarType.BOOL)
        scalar("connectionId", ScalarType.U64)
        utf8("name", nullable = true)
    }
    fn("nativeZoneColor", "jgdt_tracy_zone_color") {
        callMode = CallMode.CRITICAL
        scalar("id", ScalarType.I32)
        scalar("active", ScalarType.BOOL)
        scalar("connectionId", ScalarType.U64)
        scalar("color", ScalarType.I32)
    }
    fn("nativeZoneValue", "jgdt_tracy_zone_value") {
        callMode = CallMode.CRITICAL
        scalar("id", ScalarType.I32)
        scalar("active", ScalarType.BOOL)
        scalar("connectionId", ScalarType.U64)
        scalar("value", ScalarType.U64)
    }
    fn("nativeFrameMark", "jgdt_tracy_frame_mark_utf8") {
        utf8("name", nullable = true)
    }
    // Frame marks run once per frame and always acquire m_serialLock when connected.
    fn("nativeFrameMarkPtr", "jgdt_tracy_frame_mark_ptr") {
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeFrameMarkStart", "jgdt_tracy_frame_mark_start_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeFrameMarkStartPtr", "jgdt_tracy_frame_mark_start_ptr") {
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeFrameMarkEnd", "jgdt_tracy_frame_mark_end_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeFrameMarkEndPtr", "jgdt_tracy_frame_mark_end_ptr") {
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeFrameImagePtr", "jgdt_tracy_frame_image_ptr") {
        scalar("ptr", ScalarType.HANDLE)
        scalar("width", ScalarType.I32)
        scalar("height", ScalarType.I32)
        scalar("offset", ScalarType.I32)
        scalar("flip", ScalarType.BOOL)
    }
    fn("nativeFrameImageBuffer", "jgdt_tracy_frame_image_buf") {
        directBuffer("directBuf", capacityArg = true)
        scalar("width", ScalarType.I32)
        scalar("height", ScalarType.I32)
        scalar("offset", ScalarType.I32)
        scalar("flip", ScalarType.BOOL)
    }
    fn("nativeFrameImageBytes", "jgdt_tracy_frame_image_bytes") {
        inSpan("rgbaBytes", ArrayElem.U8, countArg = true)
        scalar("width", ScalarType.I32)
        scalar("height", ScalarType.I32)
        scalar("offset", ScalarType.I32)
        scalar("flip", ScalarType.BOOL)
    }
    fn("nativePlotDouble", "jgdt_tracy_plot_double_utf8") {
        utf8("name", nullable = true)
        scalar("value", ScalarType.F64)
    }
    fn("nativePlotDoublePtr", "jgdt_tracy_plot_double_ptr") {
        callMode = CallMode.CRITICAL
        scalar("namePtr", ScalarType.HANDLE)
        scalar("value", ScalarType.F64)
    }
    fn("nativePlotFloat", "jgdt_tracy_plot_float_utf8") {
        utf8("name", nullable = true)
        scalar("value", ScalarType.F32)
    }
    fn("nativePlotFloatPtr", "jgdt_tracy_plot_float_ptr") {
        callMode = CallMode.CRITICAL
        scalar("namePtr", ScalarType.HANDLE)
        scalar("value", ScalarType.F32)
    }
    fn("nativePlotLong", "jgdt_tracy_plot_long_utf8") {
        utf8("name", nullable = true)
        scalar("value", ScalarType.I64)
    }
    fn("nativePlotLongPtr", "jgdt_tracy_plot_long_ptr") {
        callMode = CallMode.CRITICAL
        scalar("namePtr", ScalarType.HANDLE)
        scalar("value", ScalarType.I64)
    }
    fn("nativePlotConfig", "jgdt_tracy_plot_config_utf8") {
        utf8("name", nullable = true)
        scalar("format", ScalarType.I32)
        scalar("step", ScalarType.BOOL)
        scalar("fill", ScalarType.BOOL)
        scalar("color", ScalarType.I32)
    }
    fn("nativePlotConfigPtr", "jgdt_tracy_plot_config_ptr") {
        scalar("namePtr", ScalarType.HANDLE)
        scalar("format", ScalarType.I32)
        scalar("step", ScalarType.BOOL)
        scalar("fill", ScalarType.BOOL)
        scalar("color", ScalarType.I32)
    }
    fn("nativeMessage", "jgdt_tracy_message_utf8") {
        utf8("text", nullable = true)
        scalar("color", ScalarType.I32)
    }
    fn("nativeMessageSeverity", "jgdt_tracy_message_severity_utf8") {
        scalar("severity", ScalarType.I32)
        utf8("text", nullable = true)
        scalar("color", ScalarType.I32)
    }
    fn("nativeAppInfo", "jgdt_tracy_app_info_utf8") {
        utf8("text", nullable = true)
    }
    fn("nativeSetThreadName", "jgdt_tracy_set_thread_name_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeFiberEnter", "jgdt_tracy_fiber_enter_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeFiberLeave", "jgdt_tracy_fiber_leave")
    fn("nativeMemoryAlloc", "jgdt_tracy_memory_alloc") {
        scalar("ptr", ScalarType.HANDLE)
        scalar("size", ScalarType.I64)
    }
    fn("nativeMemoryFree", "jgdt_tracy_memory_free") {
        scalar("ptr", ScalarType.HANDLE)
    }
    fn("nativeMemoryAllocNamed", "jgdt_tracy_memory_alloc_named_utf8") {
        scalar("ptr", ScalarType.HANDLE)
        scalar("size", ScalarType.I64)
        utf8("name", nullable = true)
    }
    fn("nativeMemoryAllocNamedPtr", "jgdt_tracy_memory_alloc_named_ptr") {
        scalar("ptr", ScalarType.HANDLE)
        scalar("size", ScalarType.U64)
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeMemoryFreeNamed", "jgdt_tracy_memory_free_named_utf8") {
        scalar("ptr", ScalarType.HANDLE)
        utf8("name", nullable = true)
    }
    fn("nativeMemoryFreeNamedPtr", "jgdt_tracy_memory_free_named_ptr") {
        scalar("ptr", ScalarType.HANDLE)
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeMemoryDiscard", "jgdt_tracy_memory_discard_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeMemoryDiscardPtr", "jgdt_tracy_memory_discard_ptr") {
        scalar("namePtr", ScalarType.HANDLE)
    }
    fn("nativeLockAnnounce", "jgdt_tracy_lock_announce") {
        returns = ScalarReturn.U64
        scalar("srcLocPtr", ScalarType.HANDLE)
    }
    fn("nativeLockTerminate", "jgdt_tracy_lock_terminate") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeLockBeforeLock", "jgdt_tracy_lock_before_lock") {
        returns = ScalarReturn.BOOL
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeLockAfterLock", "jgdt_tracy_lock_after_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeLockBeforeUnlock", "jgdt_tracy_lock_before_unlock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeLockAfterTryLock", "jgdt_tracy_lock_after_try_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
        scalar("acquired", ScalarType.BOOL)
    }
    fn("nativeLockCustomName", "jgdt_tracy_lock_custom_name") {
        scalar("lockPtr", ScalarType.HANDLE)
        utf8("name", nullable = true)
    }
    fn("nativeSharedLockAnnounce", "jgdt_tracy_shared_lock_announce") {
        returns = ScalarReturn.U64
        scalar("srcLocPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockTerminate", "jgdt_tracy_shared_lock_terminate") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockBeforeLock", "jgdt_tracy_shared_lock_before_lock") {
        returns = ScalarReturn.BOOL
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockAfterLock", "jgdt_tracy_shared_lock_after_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockBeforeUnlock", "jgdt_tracy_shared_lock_before_unlock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockAfterTryLock", "jgdt_tracy_shared_lock_after_try_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
        scalar("acquired", ScalarType.BOOL)
    }
    fn("nativeSharedLockBeforeSharedLock", "jgdt_tracy_shared_lock_before_shared_lock") {
        returns = ScalarReturn.BOOL
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockAfterSharedLock", "jgdt_tracy_shared_lock_after_shared_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockBeforeSharedUnlock", "jgdt_tracy_shared_lock_before_shared_unlock") {
        scalar("lockPtr", ScalarType.HANDLE)
    }
    fn("nativeSharedLockAfterTrySharedLock", "jgdt_tracy_shared_lock_after_try_shared_lock") {
        scalar("lockPtr", ScalarType.HANDLE)
        scalar("acquired", ScalarType.BOOL)
    }
    fn("nativeSharedLockCustomName", "jgdt_tracy_shared_lock_custom_name") {
        scalar("lockPtr", ScalarType.HANDLE)
        utf8("name", nullable = true)
    }
    fn("nativeGpuNewContext", "jgdt_tracy_gpu_new_context") {
        scalar("gpuTime", ScalarType.I64)
        scalar("period", ScalarType.F32)
        scalar("contextId", ScalarType.U8)
        scalar("flags", ScalarType.U8)
        scalar("type", ScalarType.U8)
    }
    fn("nativeGpuContextName", "jgdt_tracy_gpu_context_name") {
        scalar("contextId", ScalarType.U8)
        utf8("name", nullable = true)
    }
    fn("nativeGpuZoneBegin", "jgdt_tracy_gpu_zone_begin") {
        callMode = CallMode.CRITICAL
        scalar("srcLocPtr", ScalarType.HANDLE)
        scalar("queryId", ScalarType.I16)
        scalar("contextId", ScalarType.U8)
    }
    fn("nativeGpuZoneEnd", "jgdt_tracy_gpu_zone_end") {
        callMode = CallMode.CRITICAL
        scalar("queryId", ScalarType.I16)
        scalar("contextId", ScalarType.U8)
    }
    fn("nativeGpuTime", "jgdt_tracy_gpu_time") {
        callMode = CallMode.CRITICAL
        scalar("gpuTime", ScalarType.I64)
        scalar("queryId", ScalarType.I16)
        scalar("contextId", ScalarType.U8)
    }
    fn("nativeGpuCalibration", "jgdt_tracy_gpu_calibration") {
        scalar("gpuTime", ScalarType.I64)
        scalar("cpuDelta", ScalarType.I64)
        scalar("contextId", ScalarType.U8)
    }
    fn("nativeGpuTimeSync", "jgdt_tracy_gpu_time_sync") {
        scalar("gpuTime", ScalarType.I64)
        scalar("contextId", ScalarType.U8)
    }
}
