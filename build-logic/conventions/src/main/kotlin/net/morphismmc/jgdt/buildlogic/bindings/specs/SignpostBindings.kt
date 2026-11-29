package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.ScalarReturn
import net.morphismmc.jgdt.buildlogic.bindings.ScalarType
import net.morphismmc.jgdt.buildlogic.bindings.bindingsSpec

internal fun signpostBindingsSpec(): BindingsModel = bindingsSpec("SignpostNatives") {
    headerDoc = """
        Plain-C ABI for jgdt_signpost: consumed by the Java 25+ Panama FFM fast path
        and by the thin JNI shell in jgdt_signpost_jni.c. No JNI types appear here.
    """.trimIndent()

    fn("nativeIsAvailable", "jgdt_signpost_is_available") {
        returns = ScalarReturn.BOOL
    }
    fn("nativeCreateLog", "jgdt_signpost_create_log") {
        returns = ScalarReturn.HANDLE
        utf8("subsystem")
        utf8("category")
    }
    fn("nativeReleaseLog", "jgdt_signpost_release_log") {
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeIsEnabled", "jgdt_signpost_is_enabled") {
        returns = ScalarReturn.BOOL
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeGenerateId", "jgdt_signpost_generate_id") {
        returns = ScalarReturn.U64
        scalar("handle", ScalarType.HANDLE)
    }
    fn("nativeMakeIdWithPointer", "jgdt_signpost_make_id_with_pointer") {
        returns = ScalarReturn.U64
        scalar("handle", ScalarType.HANDLE)
        scalar("pointer", ScalarType.U64)
    }
    fn("nativeBeginInterval", "jgdt_signpost_begin_interval") {
        scalar("handle", ScalarType.HANDLE)
        scalar("signpostId", ScalarType.U64)
        scalar("kind", ScalarType.I32)
        utf8("message", nullable = true)
    }
    fn("nativeEndInterval", "jgdt_signpost_end_interval") {
        scalar("handle", ScalarType.HANDLE)
        scalar("signpostId", ScalarType.U64)
        scalar("kind", ScalarType.I32)
        utf8("message", nullable = true)
    }
    fn("nativeEmitEvent", "jgdt_signpost_emit_event") {
        scalar("handle", ScalarType.HANDLE)
        scalar("signpostId", ScalarType.U64)
        scalar("kind", ScalarType.I32)
        utf8("message", nullable = true)
    }
    fn("nativeEmitFrame", "jgdt_signpost_emit_frame") {
        scalar("handle", ScalarType.HANDLE)
        scalar("frameIndex", ScalarType.I64)
    }
    fn("nativeEmitPlotDouble", "jgdt_signpost_emit_plot_double") {
        scalar("handle", ScalarType.HANDLE)
        utf8("name")
        scalar("value", ScalarType.F64)
    }
    fn("nativeEmitPlotLong", "jgdt_signpost_emit_plot_long") {
        scalar("handle", ScalarType.HANDLE)
        utf8("name")
        scalar("value", ScalarType.I64)
    }
}
