package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun nvtxBindingsSpec(): BindingsModel = bindingsSpec("NvtxNatives") {
    postLoadProperty = "jgdt.nvtx.path"
    postLoadMethod = "nativeSetInjectionPath"

    fn("nativeSetInjectionPath", "jgdt_nvtx_set_injection_path") {
        osPath("path")
    }
    fn("nativeRangePush", "jgdt_nvtx_range_push_utf8") {
        returns = ScalarReturn.I32
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeRangePop", "jgdt_nvtx_range_pop") {
        returns = ScalarReturn.I32
    }
    fn("nativeRangeStart", "jgdt_nvtx_range_start_utf8") {
        returns = ScalarReturn.HANDLE
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeRangeEnd", "jgdt_nvtx_range_end") {
        scalar("rangeId", ScalarType.HANDLE)
    }
    fn("nativeMark", "jgdt_nvtx_mark_utf8") {
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeNameCategory", "jgdt_nvtx_name_category_utf8") {
        scalar("category", ScalarType.I32)
        utf8("name", nullable = true)
    }
    fn("nativeNameCurrentThread", "jgdt_nvtx_name_current_thread_utf8") {
        utf8("name", nullable = true)
    }
    fn("nativeDomainCreate", "jgdt_nvtx_domain_create_utf8") {
        returns = ScalarReturn.HANDLE
        utf8("name")
    }
    fn("nativeDomainDestroy", "jgdt_nvtx_domain_destroy") {
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeDomainRegisterString", "jgdt_nvtx_domain_register_string_utf8") {
        returns = ScalarReturn.HANDLE
        scalar("domainHandle", ScalarType.HANDLE)
        utf8("str")
    }
    fn("nativeDomainRangePush", "jgdt_nvtx_domain_range_push_utf8") {
        returns = ScalarReturn.I32
        scalar("domainHandle", ScalarType.HANDLE)
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeDomainRangePushRegistered", "jgdt_nvtx_domain_range_push_reg") {
        returns = ScalarReturn.I32
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("strHandle", ScalarType.HANDLE)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeDomainRangePop", "jgdt_nvtx_domain_range_pop") {
        returns = ScalarReturn.I32
        scalar("domainHandle", ScalarType.HANDLE)
    }
    fn("nativeDomainRangeStart", "jgdt_nvtx_domain_range_start_utf8") {
        returns = ScalarReturn.HANDLE
        scalar("domainHandle", ScalarType.HANDLE)
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeDomainRangeEnd", "jgdt_nvtx_domain_range_end") {
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("rangeId", ScalarType.HANDLE)
    }
    fn("nativeDomainMark", "jgdt_nvtx_domain_mark_utf8") {
        scalar("domainHandle", ScalarType.HANDLE)
        utf8("message", nullable = true)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeDomainMarkRegistered", "jgdt_nvtx_domain_mark_reg") {
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("strHandle", ScalarType.HANDLE)
        scalar("argbColor", ScalarType.I32)
        scalar("category", ScalarType.I32)
    }
    fn("nativeDomainNameCategory", "jgdt_nvtx_domain_name_category_utf8") {
        scalar("domainHandle", ScalarType.HANDLE)
        scalar("category", ScalarType.I32)
        utf8("name", nullable = true)
    }
}
