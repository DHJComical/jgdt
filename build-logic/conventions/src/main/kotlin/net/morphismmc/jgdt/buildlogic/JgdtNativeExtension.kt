package net.morphismmc.jgdt.buildlogic

import net.morphismmc.jgdt.buildlogic.bindings.JgdtBindingsSpec
import net.morphismmc.jgdt.buildlogic.model.NativeTarget
import net.morphismmc.jgdt.buildlogic.model.PackagingMode
import org.gradle.api.Action
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

abstract class JgdtNativeExtension {
    /** Module key dispatched to native/build.zig via -Dmodule= (tracy, itt, nvtx, pix, renderdoc). */
    abstract val zigModule: Property<String>
    abstract val libraryName: Property<String>
    abstract val nativePackage: Property<String>
    abstract val targets: SetProperty<NativeTarget>
    abstract val packagingMode: Property<PackagingMode>

    /**
     * Declarative binding surface: when at least one function is declared,
     * `generateBindings` emits the Java 8 *Natives class, the Java 25 FFM
     * *Natives class, and jgdt_<mod>_jni.c from this single definition.
     */
    val bindings = JgdtBindingsSpec()

    fun bindings(action: Action<in JgdtBindingsSpec>) {
        action.execute(bindings)
    }

    init {
        packagingMode.convention(PackagingMode.EMBEDDED)
    }
}
