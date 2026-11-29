package net.morphismmc.jgdt.buildlogic.bindings

import net.morphismmc.jgdt.buildlogic.bindings.specs.BindingSpecs
import net.morphismmc.jgdt.buildlogic.tasks.GenerateBindingsTask
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class BindingsGeneratorTest {

    private fun createTask(): GenerateBindingsTask {
        val project = ProjectBuilder.builder().build()
        return project.tasks.register("generateBindingsTest", GenerateBindingsTask::class.java).get()
    }

    @Test
    fun allModuleSpecsGenerateConsistentFourArtifacts(@TempDir tempDir: File) {
        val task = createTask()
        val modules = listOf(
            Triple("aftermath", "net.morphismmc.jgdt.aftermath", "jgdt_aftermath"),
            Triple("itt", "net.morphismmc.jgdt.itt", "jgdt_itt"),
            Triple("nvtx", "net.morphismmc.jgdt.nvtx", "jgdt_nvtx"),
            Triple("pix", "net.morphismmc.jgdt.pix", "jgdt_pix"),
            Triple("renderdoc", "net.morphismmc.jgdt.renderdoc", "jgdt_renderdoc"),
            Triple("signpost", "net.morphismmc.jgdt.signpost", "jgdt_signpost"),
            Triple("tracy", "net.morphismmc.jgdt.tracy", "jgdt_tracy"),
        )
        for ((mod, pkg, libName) in modules) {
            val model = BindingSpecs.forModule(mod)
            val modRoot = File(tempDir, mod)
            task.spec.set(model)
            task.nativePackage.set(pkg)
            task.libraryName.set(libName)
            task.zigModule.set(mod)
            task.javaMainDir.set(File(modRoot, "java8"))
            task.java25Dir.set(File(modRoot, "java25"))
            task.jniCDir.set(File(modRoot, "jni-c"))
            task.cAbiDir.set(File(modRoot, "c-abi"))
            task.generate()

            val pkgPath = pkg.replace('.', '/')
            val java8 = File(modRoot, "java8/$pkgPath/${model.nativesClass}.java").readText()
            val java25 = File(modRoot, "java25/$pkgPath/${model.nativesClass}.java").readText()
            val jniC = File(modRoot, "jni-c/jgdt_${mod}_jni.c").readText()
            val header = File(modRoot, "c-abi/jgdt_$mod.h").readText()

            assertTrue(java8.contains("private static final boolean LOADED = initLoaded();"))
            assertTrue(java25.contains("private static final boolean FFM_ACTIVE = initFfmActive();"))
            assertTrue(jniC.contains("#include \"jgdt_$mod.h\""))
            assertTrue(jniC.contains("#include \"jgdt_jni.h\""))
            assertTrue(header.contains("#include \"jgdt_export.h\""))
            if (mod == "tracy") {
                assertTrue(header.contains("intern their string argument"))
                val byName = model.functions.associateBy { it.name }
                assertEquals(CallMode.STANDARD, byName.getValue("nativeZoneBegin").callMode)
                assertEquals(CallMode.STANDARD, byName.getValue("nativeFrameMarkPtr").callMode)
                assertEquals(CallMode.STANDARD, byName.getValue("nativeFrameMarkStartPtr").callMode)
                assertEquals(CallMode.STANDARD, byName.getValue("nativeFrameMarkEndPtr").callMode)
            }
            if (mod == "pix") {
                assertTrue(header.contains("wchar_t"))
            }
            for (fn in model.functions) {
                assertTrue(header.contains("${fn.cSymbol}("), "Missing ${fn.cSymbol} in $mod header")
                assertTrue(java8.contains("${fn.name}("), "Missing ${fn.name} in $mod Java 8")
                assertTrue(java25.contains("${fn.name}("), "Missing ${fn.name} in $mod Java 25")
            }
        }
    }

    @Test
    fun emitsJniEscapingU8WideningOutSpanNonVoidReturnAndOwnedUtf8Free() {
        val model = bindingsSpec("Demo_Natives") {
            fn("native_do_work", "demo_do_work") {
                returns = OwnedUtf8("demo_free")
                scalar("b", ScalarType.U8)
                outSpan("out2", ArrayElem.I32, fixedLen = 2)
            }
        }
        val task = createTask()
        val header = task.emitCHeader("demo", model)
        val java25 = task.emitJava25("net.example.my_pkg", "Demo_Natives", "jgdt_demo", model)
        val jniC = task.emitJniC("net.example.my_pkg", "Demo_Natives", "demo", model)

        assertTrue(header.contains("JGDT_EXPORT char *demo_do_work(int32_t b, int32_t *out2);"))
        assertTrue(header.contains("JGDT_EXPORT void demo_free(char *ptr);"))

        assertTrue(jniC.contains("Java_net_example_my_1pkg_Demo_1Natives_native_1do_1work"))
        assertTrue(jniC.contains("(int32_t)(uint8_t)b"))
        assertTrue(jniC.contains("demo_free(_c_ret);"))

        assertTrue(java25.contains("(b & 0xFF)"))
        assertTrue(java25.contains("MemorySegment.copy(out2_buf, ValueLayout.JAVA_INT, 0L, out2, 0, 2);"))
        // Copy-back must run before returning the converted String.
        val copyIdx = java25.indexOf("MemorySegment.copy(out2_buf")
        val retIdx = java25.indexOf("_ret.reinterpret(Long.MAX_VALUE).getString(0L)")
        assertTrue(copyIdx in 0 until retIdx)
        assertTrue(java25.contains("MH_FREE_DEMO_FREE.invokeExact(_ret);"))
    }

    @Test
    fun emitsCriticalAndCriticalHeapModesCorrectly() {
        val model = bindingsSpec("FastNatives") {
            fn("nativeScalarLeaf", "fast_scalar") {
                returns = ScalarReturn.I32
                callMode = CallMode.CRITICAL
                scalar("x", ScalarType.I32)
            }
            fn("nativeArrayLeaf", "fast_array") {
                callMode = CallMode.CRITICAL_HEAP
                outSpan("out2", ArrayElem.U64, fixedLen = 2)
            }
        }
        val task = createTask()
        val java25 = task.emitJava25("net.example", "FastNatives", "jgdt_fast", model)

        assertTrue(java25.contains("downcall(\"fast_scalar\", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT), 1);"))
        assertTrue(java25.contains("downcall(\"fast_array\", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), 2);"))
        assertTrue(java25.contains("MemorySegment.ofArray(out2)"))
        assertFalse(java25.contains("Arena.ofConfined()"))
    }

    @Test
    fun emitsDirectBufferCapacityArgAndLosslessUtf16Helper() {
        val model = bindingsSpec("MediaNatives") {
            fn("nativeSubmit", "media_submit") {
                directBuffer("buf", capacityArg = true)
                utf16("label")
                osPath("path")
            }
        }
        val task = createTask()
        val header = task.emitCHeader("media", model)
        val jniC = task.emitJniC("net.example", "MediaNatives", "media", model)
        val java25 = task.emitJava25("net.example", "MediaNatives", "jgdt_media", model)

        assertTrue(header.contains("JGDT_EXPORT void media_submit(const void *buf, int64_t bufCap, const uint16_t *label, const jgdt_os_char_t *path);"))
        assertTrue(jniC.contains("GetDirectBufferCapacity(env, buf)"))
        assertTrue(jniC.contains("(int64_t)buf_cap"))
        assertTrue(java25.contains("FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS)"))
        assertTrue(java25.contains("(long) buf.capacity()"))
        assertTrue(java25.contains("private static MemorySegment allocateUtf16(Arena arena, String str)"))
        assertTrue(java25.contains("allocateUtf16(arena, label)"))
    }

    @Test
    fun validationRejectsInvalidSpecs() {
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("dup", "c_a")
                fn("dup", "c_b")
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badCrit", "c_a") {
                    callMode = CallMode.CRITICAL
                    utf8("s")
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badCritHeap", "c_a") {
                    callMode = CallMode.CRITICAL_HEAP
                    directBuffer("buf")
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                postLoadProperty = "demo.prop"
                postLoadMethod = "missingFn"
                fn("other", "c_other")
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badOut", "c_a") {
                    outSpan("arr", ArrayElem.I32, fixedLen = 0)
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badI32NonNullStr", "c_a") {
                    returns = ScalarReturn.I32
                    utf8("key")
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badI32StackMax", "c_a") {
                    returns = ScalarReturn.I32
                    inSpan("vec", ArrayElem.I32, nullable = true, stackMax = 4)
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                fn("badU32OutSpan", "c_a") {
                    returns = ScalarReturn.U32
                    outSpan("out", ArrayElem.I32, fixedLen = 2)
                }
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            bindingsSpec("Bad") {
                headerDoc = "bad */ comment"
                fn("ok", "c_ok")
            }
        }
        assertEquals("IttNatives", BindingSpecs.forModule("itt").nativesClass)
    }
}
