package net.morphismmc.jgdt.buildlogic.tasks

import net.morphismmc.jgdt.buildlogic.bindings.BindReturn
import net.morphismmc.jgdt.buildlogic.bindings.BindType
import net.morphismmc.jgdt.buildlogic.bindings.BindingFnModel
import net.morphismmc.jgdt.buildlogic.bindings.BindingParamModel
import net.morphismmc.jgdt.buildlogic.bindings.BindingsModel
import net.morphismmc.jgdt.buildlogic.bindings.InArr
import net.morphismmc.jgdt.buildlogic.bindings.InBuf
import net.morphismmc.jgdt.buildlogic.bindings.OnInvalid
import net.morphismmc.jgdt.buildlogic.bindings.OutArr
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Emits the three binding artifacts from a single declarative spec:
 *
 *  - Java 8 `*Natives` (native method declarations + load shim)
 *  - Java 25 FFM `*Natives` (MethodHandle downcalls, no JNI)
 *  - `jgdt_<mod>_jni.c` (thin JNI shell forwarding to the plain-C core)
 *
 * The plain-C core (`jgdt_<mod>.c/.cpp`) is handwritten: it owns all module
 * logic and is the single implementation both Java paths funnel into.
 */
@CacheableTask
abstract class GenerateBindingsTask : DefaultTask() {

    @get:Input
    abstract val spec: Property<BindingsModel>

    @get:Input
    abstract val nativePackage: Property<String>

    @get:Input
    abstract val libraryName: Property<String>

    /** Module key; drives the generated file name and the `jgdt_<mod>.h` include. */
    @get:Input
    abstract val zigModule: Property<String>

    @get:OutputDirectory
    abstract val javaMainDir: DirectoryProperty

    @get:OutputDirectory
    abstract val java25Dir: DirectoryProperty

    @get:OutputDirectory
    abstract val jniCDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val model = spec.get()
        val pkg = nativePackage.get()
        val cls = model.nativesClass
        val pkgPath = pkg.replace('.', '/')

        writeFile(
            javaMainDir.get().asFile,
            "$pkgPath/$cls.java",
            emitJava8(pkg, cls, model),
        )
        writeFile(
            java25Dir.get().asFile,
            "$pkgPath/$cls.java",
            emitJava25(pkg, cls, model),
        )
        writeFile(
            jniCDir.get().asFile,
            "jgdt_${zigModule.get()}_jni.c",
            emitJniC(pkg, cls, model),
        )
    }

    private fun writeFile(root: File, rel: String, content: String) {
        val out = File(root, rel)
        out.parentFile.mkdirs()
        out.writeText(content, StandardCharsets.UTF_8)
    }

    /* ==================== Java 8 ==================== */

    private fun emitJava8(pkg: String, cls: String, m: BindingsModel): String = buildString {
        val hasHook = m.postLoadProperty != null
        val usesDirectBuf = m.functions.any { fn -> fn.params.any { it.type == BindType.DIRECT_BUF } }
        appendLine("package $pkg;")
        appendLine()
        if (usesDirectBuf) {
            appendLine("import java.nio.ByteBuffer;")
            appendLine()
        }
        appendLine("final class $cls {")
        appendLine()
        appendLine("    static final String LIBRARY_NAME = \"${libraryName.get()}\";")
        if (hasHook) {
            appendLine("    private static volatile boolean postLoadChecked;")
        }
        if (m.javaPrelude != null) {
            appendLine()
            append(m.javaPrelude.trimIndent().prependIndent("    "))
            appendLine()
        }
        appendLine()
        appendLine("    private $cls() {}")
        appendLine()
        appendLine("    static boolean ensureLoaded() {")
        appendLine("        boolean ok = NativeLoader.load(LIBRARY_NAME);")
        emitPostLoadHook(m, indent = "        ")
        appendLine("        return ok;")
        appendLine("    }")
        appendLine()
        appendLine("    static boolean isFfmActive() {")
        appendLine("        return false;")
        appendLine("    }")
        for (fn in m.functions) {
            appendLine()
            val params = fn.params.joinToString(", ") { "${it.type.javaType} ${it.name}" }
            appendLine("    static native ${fn.returns.javaType} ${fn.name}($params);")
        }
        appendLine("}")
    }

    private fun StringBuilder.emitPostLoadHook(m: BindingsModel, indent: String) {
        val prop = m.postLoadProperty ?: return
        appendLine("${indent}if (ok && !postLoadChecked) {")
        appendLine("$indent    postLoadChecked = true;")
        appendLine("$indent    String override = System.getProperty(\"$prop\");")
        appendLine("$indent    if (override != null && !override.trim().isEmpty()) {")
        appendLine("$indent        ${m.postLoadMethod}(override.trim());")
        appendLine("$indent    }")
        appendLine("${indent}}")
    }

    /* ==================== Java 25 FFM ==================== */

    private fun emitJava25(pkg: String, cls: String, m: BindingsModel): String = buildString {
        val hasHook = m.postLoadProperty != null
        val usesUtf16 = m.functions.any { fn -> fn.params.any { it.type == BindType.UTF16 } }
        val usesDirectBuf = m.functions.any { fn -> fn.params.any { it.type == BindType.DIRECT_BUF } }

        appendLine("package $pkg;")
        appendLine()
        appendLine("import java.lang.foreign.Arena;")
        appendLine("import java.lang.foreign.FunctionDescriptor;")
        appendLine("import java.lang.foreign.Linker;")
        appendLine("import java.lang.foreign.MemorySegment;")
        appendLine("import java.lang.foreign.SymbolLookup;")
        appendLine("import java.lang.foreign.ValueLayout;")
        appendLine("import java.lang.invoke.MethodHandle;")
        if (usesUtf16) {
            appendLine("import java.nio.charset.StandardCharsets;")
        }
        if (usesDirectBuf) {
            appendLine("import java.nio.ByteBuffer;")
        }
        appendLine("import java.nio.file.Path;")
        appendLine("import java.util.Optional;")
        appendLine()
        appendLine("/**")
        appendLine(" * Java 25+ Panama FFM replacement for {@code $cls}, loaded from")
        appendLine(" * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via")
        appendLine(" * {@code SymbolLookup.libraryLookup}. Marshalling arenas are confined and")
        appendLine(" * freed per call.")
        appendLine(" */")
        appendLine("final class $cls {")
        appendLine()
        appendLine("    static final String LIBRARY_NAME = \"${libraryName.get()}\";")
        appendLine("    private static final Linker LINKER = Linker.nativeLinker();")
        appendLine("    private static final SymbolLookup LOOKUP = initLookup();")
        for (fn in m.functions) {
            emitMethodHandle(fn)
        }
        append("    private static final boolean FFM_ACTIVE = allResolved(")
        append(m.functions.joinToString(", ") { mhName(it) })
        appendLine(");")
        if (hasHook) {
            appendLine("    private static volatile boolean postLoadChecked;")
        }
        if (m.ffmPrelude != null) {
            appendLine()
            append(m.ffmPrelude.trimIndent().prependIndent("    "))
            appendLine()
        }
        appendLine()
        appendLine("    private $cls() {}")
        appendLine()
        appendLine("    private static SymbolLookup initLookup() {")
        appendLine("        try {")
        appendLine("            Path path = NativeLoader.resolveLibraryPath(LIBRARY_NAME);")
        appendLine("            if (path != null) {")
        appendLine("                return SymbolLookup.libraryLookup(path, Arena.global());")
        appendLine("            }")
        appendLine("        } catch (Throwable ignored) {")
        appendLine("        }")
        appendLine("        return null;")
        appendLine("    }")
        appendLine()
        appendLine("    private static MethodHandle downcall(String symbol, FunctionDescriptor descriptor, boolean critical) {")
        appendLine("        if (LOOKUP == null) {")
        appendLine("            return null;")
        appendLine("        }")
        appendLine("        Optional<MemorySegment> addr = LOOKUP.find(symbol);")
        appendLine("        if (addr.isEmpty()) {")
        appendLine("            return null;")
        appendLine("        }")
        appendLine("        return critical")
        appendLine("                ? LINKER.downcallHandle(addr.get(), descriptor, Linker.Option.critical(false))")
        appendLine("                : LINKER.downcallHandle(addr.get(), descriptor);")
        appendLine("    }")
        appendLine()
        appendLine("    private static boolean allResolved(MethodHandle... handles) {")
        appendLine("        for (MethodHandle handle : handles) {")
        appendLine("            if (handle == null) {")
        appendLine("                return false;")
        appendLine("            }")
        appendLine("        }")
        appendLine("        return true;")
        appendLine("    }")
        appendLine()
        appendLine("    static boolean ensureLoaded() {")
        appendLine("        boolean ok = FFM_ACTIVE;")
        emitPostLoadHook(m, indent = "        ")
        appendLine("        return ok;")
        appendLine("    }")
        appendLine()
        appendLine("    static boolean isFfmActive() {")
        appendLine("        return FFM_ACTIVE;")
        appendLine("    }")
        for (fn in m.functions) {
            appendLine()
            emitFfmMethod(fn)
        }
        appendLine("}")
    }

    private fun StringBuilder.emitMethodHandle(fn: BindingFnModel) {
        val layouts = fn.ffmSig?.map { it.ffmLayout } ?: fn.params.flatMap { p ->
            when (val m = p.marshal) {
                is InArr -> buildList {
                    add(if (m.addressAsU64) "ValueLayout.JAVA_LONG" else "ValueLayout.ADDRESS")
                    if (m.countArg) add("ValueLayout.JAVA_INT")
                }
                is OutArr -> listOf("ValueLayout.ADDRESS")
                is InBuf -> listOf("ValueLayout.JAVA_LONG")
                else -> listOf(p.type.ffmLayout)
            }
        }
        val retLayout = (fn.ffmReturn ?: fn.returns).ffmLayout
        val desc = if (retLayout.isEmpty()) {
            "FunctionDescriptor.ofVoid(${layouts.joinToString(", ")})"
        } else {
            "FunctionDescriptor.of($retLayout${layouts.joinToString("") { ", $it" }})"
        }
        appendLine("    private static final MethodHandle ${mhName(fn)} =")
        appendLine("            downcall(\"${fn.cSymbol}\", $desc, ${fn.critical});")
    }

    private fun StringBuilder.emitFfmMethod(fn: BindingFnModel) {
        val params = fn.params.joinToString(", ") { "${it.type.javaType} ${it.name}" }
        appendLine("    static ${fn.returns.javaType} ${fn.name}($params) {")
        if (fn.ffmBody != null) {
            append(fn.ffmBody.trimIndent().prependIndent("        "))
            appendLine()
            appendLine("    }")
            return
        }
        val hasStrings = fn.params.any { it.type.isString }
        // Validity guards for marshal params run before the try block.
        for (p in fn.params) {
            val bail = "return${p.marshal.let { (it as? InArr)?.invalidReturn }.let { if (it == null) "" else " $it" }};"
            when (val m = p.marshal) {
                is OutArr -> {
                    appendLine("        if (${p.name} == null || ${p.name}.length < ${m.len}) {")
                    appendLine("            return;")
                    appendLine("        }")
                }
                is InArr -> if (m.onInvalid == OnInvalid.SKIP) {
                    val conds = mutableListOf("${p.name} == null")
                    m.guard?.let { conds += it }
                    m.minLen?.let { conds += "${p.name}.length < (long) ($it)" }
                    m.maxLen?.let { conds += "${p.name}.length > $it" }
                    appendLine("        if (${conds.joinToString(" || ")}) {")
                    appendLine("            $bail")
                    appendLine("        }")
                }
                is InBuf -> {
                    val conds = mutableListOf("${p.name} == null", "!${p.name}.isDirect()")
                    m.guard?.let { conds += it }
                    m.minCap?.let { conds += "${p.name}.capacity() < (long) ($it)" }
                    appendLine("        if (${conds.joinToString(" || ")}) {")
                    appendLine("            return;")
                    appendLine("        }")
                }
                else -> Unit
            }
        }
        val needsArena = hasStrings || fn.params.any { it.marshal is InArr || it.marshal is OutArr }
        if (needsArena) {
            appendLine("        try (Arena arena = Arena.ofConfined()) {")
        } else {
            appendLine("        try {")
        }
        for (p in fn.params) {
            if (p.type.isString && p.nullable) {
                val enc = if (p.type == BindType.UTF16) ", StandardCharsets.UTF_16LE" else ""
                appendLine("            MemorySegment ${p.name}_seg = ${p.name} != null ? arena.allocateFrom(${p.name}$enc) : MemorySegment.NULL;")
            }
            when (val m = p.marshal) {
                is InArr -> when (m.onInvalid) {
                    OnInvalid.CALL_NULL -> appendLine(
                        "            MemorySegment ${p.name}_seg = ${p.name} != null && ${p.name}.length > 0" +
                            " ? arena.allocateFrom(${p.type.arrFfmLayout}, ${p.name}) : MemorySegment.NULL;"
                    )
                    OnInvalid.SKIP -> appendLine(
                        "            MemorySegment ${p.name}_seg = arena.allocateFrom(${p.type.arrFfmLayout}, ${p.name});"
                    )
                }
                is OutArr -> appendLine(
                    "            MemorySegment ${p.name}_buf = arena.allocate(${p.type.arrFfmLayout}, ${m.len});"
                )
                else -> Unit
            }
        }
        val args = fn.ffmArgs?.joinToString(", ") ?: fn.params.flatMap { p ->
            when (val m = p.marshal) {
                is InArr -> buildList {
                    add(if (m.addressAsU64) "${p.name}_seg.address()" else "${p.name}_seg")
                    if (m.countArg) {
                        add(if (m.onInvalid == OnInvalid.CALL_NULL) "${p.name} != null ? ${p.name}.length : 0" else "${p.name}.length")
                    }
                }
                is OutArr -> listOf("${p.name}_buf")
                is InBuf -> listOf(
                    // ofBuffer anchors at position(); rewind the duplicate so the
                    // FFM side reads from offset 0 like JNI GetDirectBufferAddress.
                    "MemorySegment.ofBuffer((ByteBuffer) ${p.name}.duplicate().rewind()).address()"
                )
                else -> listOf(
                    when (p.type) {
                        BindType.BOOL -> "${p.name} ? 1 : 0"
                        BindType.U8, BindType.I16 -> "(int) ${p.name}"
                        BindType.UTF8 -> if (p.nullable) "${p.name}_seg" else "arena.allocateFrom(${p.name})"
                        BindType.UTF16 -> if (p.nullable) "${p.name}_seg" else "arena.allocateFrom(${p.name}, StandardCharsets.UTF_16LE)"
                        else -> p.name
                    }
                )
            }
        }.joinToString(", ")
        val call = "MH_${fnName(fn)}.invokeExact($args)"
        // Raw-address params (InBuf) lose the liveness link once .address() is
        // taken; keep the buffer referenced until after the native call.
        val fences = fn.params.filter { it.marshal is InBuf }
        fun emitFences() {
            for (p in fences) {
                appendLine("            java.lang.ref.Reference.reachabilityFence(${p.name});")
            }
        }
        when (fn.returns) {
            BindReturn.VOID -> {
                appendLine("            $call;")
                emitFences()
            }
            BindReturn.BOOL -> {
                if (fences.isEmpty()) {
                    appendLine("            return ((int) $call) != 0;")
                } else {
                    appendLine("            int _r = (int) $call;")
                    emitFences()
                    appendLine("            return _r != 0;")
                }
            }
            BindReturn.UTF8 -> {
                appendLine("            MemorySegment ret = (MemorySegment) $call;")
                emitFences()
                appendLine("            if (ret == null || ret.address() == 0L) {")
                appendLine("                return null;")
                appendLine("            }")
                appendLine("            return ret.reinterpret(Long.MAX_VALUE).getString(0);")
            }
            else -> {
                if (fences.isEmpty()) {
                    appendLine("            return (${fn.returns.javaType}) $call;")
                } else {
                    appendLine("            ${fn.returns.javaType} _r = (${fn.returns.javaType}) $call;")
                    emitFences()
                    appendLine("            return _r;")
                }
            }
        }
        for (p in fn.params) {
            val m = p.marshal as? OutArr ?: continue
            for (i in 0 until m.len) {
                appendLine("            ${p.name}[$i] = ${p.name}_buf.get(${p.type.arrFfmLayout}, ${i * p.type.arrElemSize});")
            }
        }
        appendLine("        } catch (Throwable t) {")
        appendLine("            throw new IllegalStateException(t);")
        appendLine("        }")
        appendLine("    }")
    }

    private fun mhName(fn: BindingFnModel) = "MH_${fnName(fn)}"

    /** nativeDomainCreate -> DOMAIN_CREATE */
    private fun fnName(fn: BindingFnModel): String {
        val base = fn.name.removePrefix("native")
        return base.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").uppercase()
    }

    /* ==================== JNI C ==================== */

    private fun emitJniC(pkg: String, cls: String, m: BindingsModel): String = buildString {
        val jniHeader = "${pkg.replace('.', '_')}_${cls}.h"
        val mod = zigModule.get()
        appendLine("/* GENERATED by :generateBindings from the jgdtNative.bindings spec in")
        appendLine(" * build.gradle.kts. Do not edit; the canonical definition lives there.")
        appendLine(" * Thin JNI shell over the plain-C ABI in jgdt_${mod}.h. */")
        appendLine()
        appendLine("#include \"$jniHeader\"")
        appendLine("#include \"jgdt_${mod}.h\"")
        appendLine()
        appendLine("static const char *get_utf(JNIEnv *env, jstring str) {")
        appendLine("    return str != NULL ? (*env)->GetStringUTFChars(env, str, NULL) : NULL;")
        appendLine("}")
        appendLine()
        appendLine("static void release_utf(JNIEnv *env, jstring str, const char *utf) {")
        appendLine("    if (utf != NULL) {")
        appendLine("        (*env)->ReleaseStringUTFChars(env, str, utf);")
        appendLine("    }")
        appendLine("}")
        if (m.functions.any { f -> f.params.any { it.type == BindType.UTF16 || it.windowsType == BindType.UTF16 } }) {
            appendLine()
            appendLine("static const jchar *get_chars(JNIEnv *env, jstring str) {")
            appendLine("    return str != NULL ? (*env)->GetStringChars(env, str, NULL) : NULL;")
            appendLine("}")
            appendLine()
            appendLine("static void release_chars(JNIEnv *env, jstring str, const jchar *chars) {")
            appendLine("    if (chars != NULL) {")
            appendLine("        (*env)->ReleaseStringChars(env, str, chars);")
            appendLine("    }")
            appendLine("}")
        }
        if (m.jniPrelude != null) {
            appendLine()
            append(m.jniPrelude)
            appendLine()
        }
        for (fn in m.functions) {
            appendLine()
            emitJniFn(pkg, cls, fn)
        }
    }

    private fun StringBuilder.emitJniFn(pkg: String, cls: String, fn: BindingFnModel) {
        val jniName = "Java_${pkg.replace('.', '_')}_${cls}_${fn.name}"
        val strings = fn.params.filter { it.type.isString }
        val usesEnv = strings.isNotEmpty() || fn.returns == BindReturn.UTF8 ||
            fn.params.any { it.marshal != null }

        val paramList = fn.params.joinToString(", ") { "${it.type.jniType} ${it.name}" }
        val sig = if (paramList.isEmpty()) "JNIEnv *env, jclass cls" else "JNIEnv *env, jclass cls, $paramList"
        appendLine("JNIEXPORT ${fn.returns.jniType} JNICALL $jniName")
        appendLine("  ($sig) {")
        appendLine("    (void)cls;")
        if (fn.jniBody != null) {
            append(fn.jniBody.trimIndent().prependIndent("    "))
            appendLine()
            appendLine("}")
            return
        }
        if (!usesEnv) {
            appendLine("    (void)env;")
        }

        val nonNull = strings.filter { !it.nullable }
        if (nonNull.isNotEmpty()) {
            val cond = nonNull.joinToString(" || ") { "${it.name} == NULL" }
            val ret = fn.nullCheckReturn ?: fn.returns.jniDefault
            appendLine("    if ($cond) {")
            appendLine("        return${if (ret.isEmpty()) "" else " $ret"};")
            appendLine("    }")
        }

        if (fn.cSymbolWindows != null) {
            appendLine("#if defined(_WIN32)")
            emitJniCallBody(fn, fn.cSymbolWindows) { it.windowsType ?: it.type }
            appendLine("#else")
            emitJniCallBody(fn, fn.cSymbol) { it.type }
            appendLine("#endif")
        } else {
            emitJniCallBody(fn, fn.cSymbol) { it.type }
        }
        appendLine("}")
    }

    /** Emits marshal -> guarded call -> release -> return for one concrete param typing. */
    private fun StringBuilder.emitJniCallBody(
        fn: BindingFnModel,
        cSymbol: String,
        typeOf: (BindingParamModel) -> BindType,
    ) {
        val strings = fn.params.filter { typeOf(it).isString }
        val nonNull = strings.filter { !it.nullable }

        fun bail(ret: String? = null) {
            for (p in strings) {
                when (typeOf(p)) {
                    BindType.UTF8 -> appendLine("        release_utf(env, ${p.name}, ${p.name}_utf);")
                    BindType.UTF16 -> appendLine("        release_chars(env, ${p.name}, ${p.name}_utf);")
                    else -> Unit
                }
            }
            appendLine("        return${ret?.let { " $it" } ?: ""};")
        }

        /** Core-call argument list; [nullArr]'s contribution becomes NULL/0. */
        fun coreArgs(nullArr: BindingParamModel? = null) = fn.cArgs?.joinToString(", ")
            ?: fn.params.flatMap { p ->
                if (p === nullArr) {
                    buildList {
                        add("NULL")
                        if ((p.marshal as? InArr)?.countArg == true) add("0")
                    }
                } else when (val m = p.marshal) {
                    is InArr -> buildList {
                        add(
                            if (m.addressAsU64) "(uint64_t)(uintptr_t)${p.name}_ptr"
                            else "(const ${p.type.arrElemC} *)${p.name}_ptr"
                        )
                        if (m.countArg) add("(int32_t)${p.name}_len")
                    }
                    is OutArr -> listOf("${p.name}_buf")
                    is InBuf -> listOf("(uint64_t)(uintptr_t)${p.name}_addr")
                    else -> listOf(
                        when (typeOf(p)) {
                            BindType.UTF8 -> "${p.name}_utf"
                            BindType.UTF16 -> "(const uint16_t *)${p.name}_utf"
                            else -> "(${typeOf(p).cCast})${p.name}"
                        }
                    )
                }
            }.joinToString(", ")

        // Phase 1: pure marshal checks and length/buffer decls (nothing allocated,
        // so early returns are safe before strings are marshalled).
        for (p in fn.params) {
            when (val m = p.marshal) {
                is OutArr -> {
                    appendLine("    if (${p.name} == NULL || (*env)->GetArrayLength(env, ${p.name}) < ${m.len}) {")
                    appendLine("        return;")
                    appendLine("    }")
                    appendLine("    ${p.type.arrElemC} ${p.name}_buf[${m.len}] = {0};")
                }
                is InArr -> {
                    appendLine("    jsize ${p.name}_len = ${p.name} != NULL ? (*env)->GetArrayLength(env, ${p.name}) : 0;")
                    if (m.onInvalid == OnInvalid.SKIP) {
                        val conds = mutableListOf("${p.name} == NULL")
                        m.guard?.let { conds += it }
                        m.minLen?.let { conds += "${p.name}_len < (int64_t)($it)" }
                        m.maxLen?.let { conds += "${p.name}_len > $it" }
                        appendLine("    if (${conds.joinToString(" || ")}) {")
                        appendLine("        return${m.invalidReturn?.let { " $it" } ?: ""};")
                        appendLine("    }")
                    }
                }
                is InBuf -> {
                    val conds = mutableListOf("${p.name} == NULL")
                    m.guard?.let { conds += it }
                    appendLine("    if (${conds.joinToString(" || ")}) {")
                    appendLine("        return;")
                    appendLine("    }")
                }
                else -> Unit
            }
        }

        // Phase 2: string marshal.
        for (p in strings) {
            when (typeOf(p)) {
                BindType.UTF8 -> appendLine("    const char *${p.name}_utf = get_utf(env, ${p.name});")
                BindType.UTF16 -> appendLine("    const jchar *${p.name}_utf = get_chars(env, ${p.name});")
                else -> Unit
            }
        }
        if (fn.returns == BindReturn.UTF8) {
            appendLine("    const char *_ret = NULL;")
        }

        // Phase 3: CALL_NULL arrays still invoke the core with NULL/0.
        for (p in fn.params) {
            val m = p.marshal as? InArr ?: continue
            if (m.onInvalid != OnInvalid.CALL_NULL) continue
            appendLine("    if (${p.name} == NULL || ${p.name}_len <= 0) {")
            if (fn.returns == BindReturn.VOID) {
                appendLine("        $cSymbol(${coreArgs(nullArr = p)});")
            } else {
                appendLine("        ${fn.returns.jniType} _null_result = (${fn.returns.jniType})$cSymbol(${coreArgs(nullArr = p)});")
            }
            for (sp in strings) {
                when (typeOf(sp)) {
                    BindType.UTF8 -> appendLine("        release_utf(env, ${sp.name}, ${sp.name}_utf);")
                    BindType.UTF16 -> appendLine("        release_chars(env, ${sp.name}, ${sp.name}_utf);")
                    else -> Unit
                }
            }
            if (fn.returns == BindReturn.VOID) {
                appendLine("        return;")
            } else {
                appendLine("        return _null_result;")
            }
            appendLine("    }")
        }

        // Phase 4: marshal acquisitions; failure releases strings and bails.
        for (p in fn.params) {
            when (val m = p.marshal) {
                is InArr -> {
                    if (m.maxLen != null) {
                        appendLine("    ${p.type.arrElemJni} ${p.name}_ptr[${m.maxLen}] = {0};")
                        appendLine("    (*env)->Get${p.type.arrRegion}ArrayRegion(env, ${p.name}, 0, ${p.name}_len, ${p.name}_ptr);")
                    } else {
                        appendLine("    ${p.type.arrElemJni} *${p.name}_ptr = (*env)->Get${p.type.arrRegion}ArrayElements(env, ${p.name}, NULL);")
                        appendLine("    if (${p.name}_ptr == NULL) {")
                        bail((p.marshal as? InArr)?.invalidReturn)
                        appendLine("    }")
                    }
                }
                is InBuf -> {
                    appendLine("    void *${p.name}_addr = (*env)->GetDirectBufferAddress(env, ${p.name});")
                    appendLine("    jlong ${p.name}_cap = (*env)->GetDirectBufferCapacity(env, ${p.name});")
                    val conds = mutableListOf("${p.name}_addr == NULL")
                    m.minCap?.let { conds += "${p.name}_cap < (int64_t)($it)" }
                    appendLine("    if (${conds.joinToString(" || ")}) {")
                    bail()
                    appendLine("    }")
                }
                else -> Unit
            }
        }

        val call = "$cSymbol(${coreArgs()})"
        // When callOnOom is set, the core tolerates NULL strings and is invoked
        // even if marshalling failed; otherwise non-null params guard the call.
        val needsGuard = nonNull.isNotEmpty() && !fn.callOnOom
        val nonNullUtfGuard = nonNull.joinToString(" && ") { "${it.name}_utf != NULL" }

        if (fn.returns == BindReturn.VOID) {
            if (needsGuard) {
                appendLine("    if ($nonNullUtfGuard) {")
                appendLine("        $call;")
                appendLine("    }")
            } else {
                appendLine("    $call;")
            }
        } else {
            appendLine("    ${fn.returns.jniType} result = ${fn.returns.jniDefault};")
            var indent = "    "
            // jstring non-null but marshal failed (OOM) -> module-specific return.
            for (p in strings.filter { it.oomReturn != null }) {
                appendLine("${indent}if (${p.name} != NULL && ${p.name}_utf == NULL) {")
                appendLine("$indent    result = (${fn.returns.jniType})${p.oomReturn};")
                appendLine("$indent} else {")
                indent += "    "
            }
            if (needsGuard) {
                appendLine("${indent}if ($nonNullUtfGuard) {")
                indent += "    "
            }
            val assign = when (fn.returns) {
                BindReturn.BOOL -> "result = $call != 0 ? JNI_TRUE : JNI_FALSE"
                BindReturn.UTF8 -> "_ret = $call"
                else -> "result = (${fn.returns.jniType})$call"
            }
            appendLine("$indent$assign;")
            if (needsGuard) {
                indent = indent.dropLast(4)
                appendLine("$indent}")
            }
            strings.filter { it.oomReturn != null }.forEach { _ ->
                indent = indent.dropLast(4)
                appendLine("$indent}")
            }
        }

        // Phase 5: marshal epilogue (pin releases, out-array copy-back).
        for (p in fn.params) {
            when (val m = p.marshal) {
                is InArr -> if (m.maxLen == null) {
                    appendLine("    (*env)->Release${p.type.arrRegion}ArrayElements(env, ${p.name}, ${p.name}_ptr, JNI_ABORT);")
                }
                is OutArr ->
                    appendLine("    (*env)->Set${p.type.arrRegion}ArrayRegion(env, ${p.name}, 0, ${m.len}, (const ${p.type.arrElemJni} *)${p.name}_buf);")
                else -> Unit
            }
        }
        for (p in strings) {
            when (typeOf(p)) {
                BindType.UTF8 -> appendLine("    release_utf(env, ${p.name}, ${p.name}_utf);")
                BindType.UTF16 -> appendLine("    release_chars(env, ${p.name}, ${p.name}_utf);")
                else -> Unit
            }
        }
        if (fn.returns == BindReturn.UTF8) {
            appendLine("    result = _ret != NULL ? (*env)->NewStringUTF(env, _ret) : NULL;")
        }
        if (fn.returns != BindReturn.VOID) {
            appendLine("    return result;")
        }
    }
}
