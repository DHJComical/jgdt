package net.morphismmc.jgdt.buildlogic

import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.specs.BindingSpecs
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

abstract class JgdtNativeExtension {
    /** Module key dispatched to native/build.zig via -Dmodule= (tracy, itt, nvtx, pix, renderdoc, signpost, aftermath). */
    abstract val zigModule: Property<String>
    abstract val libraryName: Property<String>
    abstract val nativePackage: Property<String>
    abstract val targets: SetProperty<NativeTarget>
    abstract val packagingMode: Property<PackagingMode>

    /**
     * Declarative binding model; defaults via convention to `BindingSpecs.forModule(zigModule)`.
     */
    abstract val bindingsSpec: Property<BindingsModel>

    init {
        packagingMode.convention(PackagingMode.EMBEDDED)
        bindingsSpec.convention(zigModule.map(BindingSpecs::forModule))
    }
}
