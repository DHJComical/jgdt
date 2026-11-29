package net.morphismmc.jgdt.buildlogic.bindings.specs

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel

object BindingSpecs {

    private val registry: Map<String, () -> BindingsModel> = mapOf(
        "itt" to ::ittBindingsSpec,
        "nvtx" to ::nvtxBindingsSpec,
        "pix" to ::pixBindingsSpec,
        "renderdoc" to ::renderdocBindingsSpec,
        "tracy" to ::tracyBindingsSpec,
    )

    fun forModule(zigModule: String): BindingsModel =
        registry[zigModule]?.invoke()
            ?: error("No binding spec registered for zigModule '$zigModule'")
}
