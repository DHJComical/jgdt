package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.CallMode
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun ittBindingsSpec(): BindingsModel = bindingsSpec("IttNatives") {
    postLoadProperty = "jgdt.itt.path"
    postLoadMethod = "nativeSetCollectorPath"

    fn("nativeSetCollectorPath", "jgdt_itt_set_collector_path") {
        osPath("path")
    }
    fn("nativeDomainCreate", "jgdt_itt_domain_create_utf8") {
        returns = ScalarReturn.HANDLE
        utf8("name")
    }
    fn("nativeDomainSetEnabled", "jgdt_itt_domain_set_enabled") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("enabled", ScalarType.BOOL)
    }
    fn("nativeDomainIsEnabled", "jgdt_itt_domain_is_enabled") {
        returns = ScalarReturn.BOOL
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeStringHandleCreate", "jgdt_itt_string_handle_create_utf8") {
        returns = ScalarReturn.HANDLE
        utf8("value")
    }
    fn("nativeTaskBegin", "jgdt_itt_task_begin") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("stringHandle", ScalarType.HANDLE)
    }
    fn("nativeTaskEnd", "jgdt_itt_task_end") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeFrameBegin", "jgdt_itt_frame_begin") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeFrameEnd", "jgdt_itt_frame_end") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeMarker", "jgdt_itt_marker") {
        callMode = CallMode.CRITICAL
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("stringHandle", ScalarType.HANDLE)
        scalar("scope", ScalarType.I32)
    }
    fn("nativeCounterCreate", "jgdt_itt_counter_create_utf8") {
        returns = ScalarReturn.HANDLE
        utf8("name")
        utf8("domainName")
        scalar("metadataType", ScalarType.I32)
    }
    fn("nativeCounterSetLong", "jgdt_itt_counter_set_long") {
        callMode = CallMode.CRITICAL
        scalar("counterHandle", ScalarType.HANDLE)
        scalar("type", ScalarType.I32)
        scalar("value", ScalarType.I64)
    }
    fn("nativeCounterSetDouble", "jgdt_itt_counter_set_double") {
        callMode = CallMode.CRITICAL
        scalar("counterHandle", ScalarType.HANDLE)
        scalar("type", ScalarType.I32)
        scalar("value", ScalarType.F64)
    }
    fn("nativeCounterIncDelta", "jgdt_itt_counter_inc_delta") {
        callMode = CallMode.CRITICAL
        scalar("counterHandle", ScalarType.HANDLE)
        scalar("delta", ScalarType.U64)
    }
    fn("nativeCounterDecDelta", "jgdt_itt_counter_dec_delta") {
        callMode = CallMode.CRITICAL
        scalar("counterHandle", ScalarType.HANDLE)
        scalar("delta", ScalarType.U64)
    }
    fn("nativeCounterDestroy", "jgdt_itt_counter_destroy") {
        scalar("counterHandle", ScalarType.HANDLE)
    }
    fn("nativeThreadSetName", "jgdt_itt_thread_set_name_utf8") {
        utf8("name")
    }
    fn("nativePause", "jgdt_itt_pause")
    fn("nativeResume", "jgdt_itt_resume")
    fn("nativeDetach", "jgdt_itt_detach")
}
