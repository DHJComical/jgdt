package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel

object BindingSpecs {

    private val registry: Map<String, () -> BindingsModel> = mapOf(
        "aftermath" to ::aftermathBindingsSpec,
        "itt" to ::ittBindingsSpec,
        "nvtx" to ::nvtxBindingsSpec,
        "pix" to ::pixBindingsSpec,
        "renderdoc" to ::renderdocBindingsSpec,
        "signpost" to ::signpostBindingsSpec,
        "tracy" to ::tracyBindingsSpec,
    )

    fun forModule(zigModule: String): BindingsModel =
        registry[zigModule]?.invoke()
            ?: error("No binding spec registered for zigModule '$zigModule'")
}
