package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.ArrayElem
import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.OwnedUtf8
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun aftermathBindingsSpec(): BindingsModel = bindingsSpec("AftermathNatives") {
    headerDoc = """
        Plain-C ABI for jgdt_aftermath: consumed by the Java 25+ Panama FFM fast path
        and by the thin JNI shell in jgdt_aftermath_jni.c. No JNI types appear here.
    """.trimIndent()

    fn("nativeAttach", "jgdt_aftermath_attach") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadDefault", "jgdt_aftermath_load_default") {
        returns = ScalarReturn.HANDLE
    }
    fn("nativeLoadPath", "jgdt_aftermath_load_path") {
        returns = ScalarReturn.HANDLE
        osPath("explicitPath")
    }
    fn("nativeSetApiVersionOverride", "jgdt_aftermath_set_api_version_override") {
        scalar("version", ScalarType.U32)
    }
    fn("nativeGetNegotiatedApiVersion", "jgdt_aftermath_get_negotiated_api_version") {
        returns = ScalarReturn.U32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeEnableGpuCrashDumps", "jgdt_aftermath_enable_gpu_crash_dumps") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        osPath("dumpDir", nullable = true)
        scalar("watchedApis", ScalarType.U32)
        scalar("featureFlags", ScalarType.U32)
    }
    fn("nativeDisableGpuCrashDumps", "jgdt_aftermath_disable_gpu_crash_dumps") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeSetDescription", "jgdt_aftermath_set_description") {
        scalar("key", ScalarType.U32)
        utf8("value", nullable = true)
    }
    fn("nativeClearDescriptions", "jgdt_aftermath_clear_descriptions") {
    }
    fn("nativeGetCrashDumpStatus", "jgdt_aftermath_get_crash_dump_status") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeGetDumpCount", "jgdt_aftermath_get_dump_count") {
        returns = ScalarReturn.I32
    }
    fn("nativeGetLastDumpPath", "jgdt_aftermath_get_last_dump_path") {
        returns = OwnedUtf8("jgdt_aftermath_free_string")
    }
    fn("nativeRecordMarker", "jgdt_aftermath_record_marker") {
        returns = ScalarReturn.U64
        utf8("label")
    }
    fn("nativeResolveRecordedMarker", "jgdt_aftermath_resolve_recorded_marker") {
        returns = OwnedUtf8("jgdt_aftermath_free_string")
        scalar("markerId", ScalarType.U64)
    }
    fn("nativeDx12Initialize", "jgdt_aftermath_dx12_initialize") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("featureFlags", ScalarType.U32)
        scalar("d3d12Device", ScalarType.U64)
    }
    fn("nativeDx12CreateContextHandle", "jgdt_aftermath_dx12_create_context_handle") {
        returns = ScalarReturn.HANDLE
        scalar("handle", ScalarType.HANDLE)
        scalar("d3d12CommandList", ScalarType.U64)
    }
    fn("nativeReleaseContextHandle", "jgdt_aftermath_release_context_handle") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("contextHandle", ScalarType.HANDLE)
    }
    fn("nativeSetEventMarker", "jgdt_aftermath_set_event_marker") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("contextHandle", ScalarType.HANDLE)
        utf8("label", nullable = true)
    }
    fn("nativeSetEventMarkerId", "jgdt_aftermath_set_event_marker_id") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("contextHandle", ScalarType.HANDLE)
        scalar("markerId", ScalarType.U64)
    }
    fn("nativeDx12RegisterResource", "jgdt_aftermath_dx12_register_resource") {
        returns = ScalarReturn.HANDLE
        scalar("handle", ScalarType.HANDLE)
        scalar("d3d12Resource", ScalarType.U64)
    }
    fn("nativeDx12UnregisterResource", "jgdt_aftermath_dx12_unregister_resource") {
        returns = ScalarReturn.I32
        scalar("handle", ScalarType.HANDLE)
        scalar("resourceHandle", ScalarType.HANDLE)
    }
    fn("nativeDecodeToJson", "jgdt_aftermath_decode_to_json") {
        returns = OwnedUtf8("jgdt_aftermath_free_string")
        scalar("handle", ScalarType.HANDLE)
        inSpan("dumpData", ArrayElem.U8, countArg = true, nullable = true)
        scalar("decoderFlags", ScalarType.U32)
        scalar("formatterFlags", ScalarType.U32)
    }
}
