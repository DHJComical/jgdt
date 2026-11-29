package net.morphismmc.jgdt.buildlogic.bindings

import java.io.Serializable

/**
 * Declarative single-source-of-truth model for one native binding surface.
 * A module declares functions once (Kotlin DSL in build.gradle.kts) and
 * GenerateBindingsTask emits the three artifacts that must never diverge:
 * the Java 8 `*Natives` class, the Java 25 FFM `*Natives` class, and the
 * thin `jgdt_<mod>_jni.c` JNI forwarding shell.
 */

enum class BindType(
    val javaType: String,
    val jniType: String,
    /** Cast applied when forwarding the value into the plain-C core ABI. */
    val cCast: String,
    /** FFM carrier layout used in FunctionDescriptor. */
    val ffmLayout: String,
) {
    HANDLE("long", "jlong", "uint64_t", "ValueLayout.JAVA_LONG"),
    I32("int", "jint", "int32_t", "ValueLayout.JAVA_INT"),
    BOOL("boolean", "jboolean", "int32_t", "ValueLayout.JAVA_INT"),
    I64("long", "jlong", "int64_t", "ValueLayout.JAVA_LONG"),
    U64("long", "jlong", "uint64_t", "ValueLayout.JAVA_LONG"),
    F32("float", "jfloat", "float", "ValueLayout.JAVA_FLOAT"),
    F64("double", "jdouble", "double", "ValueLayout.JAVA_DOUBLE"),
    /** Java byte widened to int32 at the C ABI boundary (core takes int32_t). */
    U8("byte", "jbyte", "int32_t", "ValueLayout.JAVA_INT"),
    /** Java short widened to int32 at the C ABI boundary (core takes int32_t). */
    I16("short", "jshort", "int32_t", "ValueLayout.JAVA_INT"),
    /** jstring -> GetStringUTFChars -> const char* (modified UTF-8). */
    UTF8("String", "jstring", "const char *", "ValueLayout.ADDRESS"),
    /** jstring -> GetStringChars -> const uint16_t* (zero-conversion jchar passthrough). */
    UTF16("String", "jstring", "const uint16_t *", "ValueLayout.ADDRESS"),
    /** Signature-only carriers; marshalling comes from BindingParamModel.marshal. */
    DIRECT_BUF("ByteBuffer", "jobject", "uint64_t", "ValueLayout.ADDRESS"),
    I32_ARR("int[]", "jintArray", "int32_t *", "ValueLayout.ADDRESS"),
    F32_ARR("float[]", "jfloatArray", "float *", "ValueLayout.ADDRESS"),
    U64_ARR("long[]", "jlongArray", "uint64_t *", "ValueLayout.ADDRESS"),
    U8_ARR("byte[]", "jbyteArray", "uint8_t *", "ValueLayout.ADDRESS"),
    ;

    val isString: Boolean get() = this == UTF8 || this == UTF16
    val isScalar: Boolean get() = !isString

    /** JNI element type for *_ARR carriers (jint/jfloat/jlong/jbyte). */
    val arrElemJni: String
        get() = when (this) {
            I32_ARR -> "jint"; F32_ARR -> "jfloat"; U64_ARR -> "jlong"; U8_ARR -> "jbyte"
            else -> error("$this is not an array type")
        }

    /** C element type for *_ARR carriers (int32_t/float/uint64_t/uint8_t). */
    val arrElemC: String
        get() = when (this) {
            I32_ARR -> "int32_t"; F32_ARR -> "float"; U64_ARR -> "uint64_t"; U8_ARR -> "uint8_t"
            else -> error("$this is not an array type")
        }

    /** GetXxxArrayRegion/SetXxxArrayRegion suffix (Int/Float/Long/Byte). */
    val arrRegion: String
        get() = when (this) {
            I32_ARR -> "Int"; F32_ARR -> "Float"; U64_ARR -> "Long"; U8_ARR -> "Byte"
            else -> error("$this is not an array type")
        }

    /** FFM element layout for *_ARR carriers (JAVA_INT/JAVA_FLOAT/JAVA_LONG/JAVA_BYTE). */
    val arrFfmLayout: String
        get() = when (this) {
            I32_ARR -> "ValueLayout.JAVA_INT"; F32_ARR -> "ValueLayout.JAVA_FLOAT"
            U64_ARR -> "ValueLayout.JAVA_LONG"; U8_ARR -> "ValueLayout.JAVA_BYTE"
            else -> error("$this is not an array type")
        }

    /** Element size in bytes for *_ARR carriers. */
    val arrElemSize: Int
        get() = when (this) {
            I32_ARR, F32_ARR -> 4; U64_ARR -> 8; U8_ARR -> 1
            else -> error("$this is not an array type")
        }
}

enum class BindReturn(
    val javaType: String,
    val jniType: String,
    val cType: String,
    /** FFM layout for FunctionDescriptor.of ("" = ofVoid). */
    val ffmLayout: String,
) {
    VOID("void", "void", "void", ""),
    BOOL("boolean", "jboolean", "int32_t", "ValueLayout.JAVA_INT"),
    I32("int", "jint", "int32_t", "ValueLayout.JAVA_INT"),
    HANDLE("long", "jlong", "uint64_t", "ValueLayout.JAVA_LONG"),
    I64("long", "jlong", "int64_t", "ValueLayout.JAVA_LONG"),
    U64("long", "jlong", "uint64_t", "ValueLayout.JAVA_LONG"),
    F32("float", "jfloat", "float", "ValueLayout.JAVA_FLOAT"),
    F64("double", "jdouble", "double", "ValueLayout.JAVA_DOUBLE"),
    /** const char* result -> jstring via NewStringUTF / reinterpret+getString. */
    UTF8("String", "jstring", "const char *", "ValueLayout.ADDRESS"),
    ;

    /** C expression suffix converting the core result to the JNI return type. */
    val jniDefault: String
        get() = when (this) {
            VOID -> ""
            BOOL -> "JNI_FALSE"
            UTF8 -> "NULL"
            else -> "0"
        }
}

/** What to do when an in-array/buffer fails its validity checks. */
enum class OnInvalid {
    /** Bail out of the function (plain return, or invalidReturn value). */
    SKIP,
    /** Still invoke the core, passing NULL pointer and 0 count. */
    CALL_NULL,
}

/**
 * Marshalling recipe for signature-carrier param types (*_ARR, DIRECT_BUF).
 * Expressions in [InArray.minLen], [InArray.guard], [InBuf.minCap],
 * [InBuf.guard] are written once and emitted verbatim into both the JNI C body
 * and the FFM Java body, so they must be valid in both languages
 * (e.g. "width <= 0 || height <= 0", "width * height * 4").
 */
sealed interface ParamMarshal : Serializable

/** out fixed-size array: stack buffer[N] -> call -> SetXxxArrayRegion copy-back. */
data class OutArr(val len: Int) : ParamMarshal

/** in array made available to the core for the call duration. */
data class InArr(
    /** The C signature also takes an element-count argument right after the pointer. */
    val countArg: Boolean = false,
    /** Pointer passed as uint64_t (C) / .address() (FFM) instead of element-pointer/MemorySegment. */
    val addressAsU64: Boolean = false,
    /** Fixed upper bound: copy via GetXxxArrayRegion into a stack buffer[maxLen]. */
    val maxLen: Int? = null,
    /** Minimum element count expression (e.g. "1", "width * height * 4"). */
    val minLen: String? = null,
    val onInvalid: OnInvalid = OnInvalid.SKIP,
    /** Extra guard expression appended to the invalid check (SKIP only). */
    val guard: String? = null,
    /** Literal returned on invalid input for non-void functions (e.g. "3"). */
    val invalidReturn: String? = null,
) : ParamMarshal

/** in direct ByteBuffer unwrapped to its raw address for the call. */
data class InBuf(
    /** Required capacity in bytes expression (e.g. "width * height * 4"). */
    val minCap: String? = null,
    /** Extra guard expression appended to the invalid check. */
    val guard: String? = null,
) : ParamMarshal

/** Serializable snapshot consumed as @Input by GenerateBindingsTask. */
data class BindingParamModel(
    val name: String,
    val type: BindType,
    val nullable: Boolean,
    /** Windows-only override of [type] in the JNI shell (e.g. UTF8 -> UTF16 passthrough). */
    val windowsType: BindType? = null,
    /**
     * C expression returned when the JVM string marshal fails (OOM) for a
     * non-null jstring. Only meaningful on nullable string params.
     */
    val oomReturn: String? = null,
    /** Marshalling recipe for signature-carrier types; null = signature-only. */
    val marshal: ParamMarshal? = null,
) : Serializable

data class BindingFnModel(
    val name: String,
    val cSymbol: String,
    /** Windows-only C symbol used in the JNI shell when a param declares windowsType. */
    val cSymbolWindows: String? = null,
    val returns: BindReturn,
    val critical: Boolean,
    val params: List<BindingParamModel>,
    /** Raw C statements replacing the generated JNI body (escape hatch for bespoke functions). */
    val jniBody: String? = null,
    /** Raw Java statements replacing the generated FFM method body. */
    val ffmBody: String? = null,
    /** C literal returned when a non-nullable jstring arg is NULL (default: the return type's zero). */
    val nullCheckReturn: String? = null,
    /** When true, forward to the core even if string marshalling failed (NULL utf). */
    val callOnOom: Boolean = false,
    /** Raw C argument expressions replacing the generated core-call args. */
    val cArgs: List<String>? = null,
    /** Raw Java argument expressions replacing the generated FFM invokeExact args. */
    val ffmArgs: List<String>? = null,
    /** FFM descriptor layouts when the C signature differs from the Java params. */
    val ffmSig: List<BindType>? = null,
    /** C return type for the FFM descriptor when it differs from the Java return. */
    val ffmReturn: BindReturn? = null,
) : Serializable

data class BindingsModel(
    val nativesClass: String,
    /** System property checked once after successful load; empty/null disables the hook. */
    val postLoadProperty: String?,
    /** Java method invoked with the trimmed property value; required when property is set. */
    val postLoadMethod: String?,
    /** Raw C emitted between the includes and the generated functions (defines, helpers). */
    val jniPrelude: String? = null,
    /** Raw Java emitted inside the Java 8 class body (extra fields, helpers). */
    val javaPrelude: String? = null,
    /** Raw Java emitted inside the FFM class body (constants, private helpers). */
    val ffmPrelude: String? = null,
    val functions: List<BindingFnModel>,
) : Serializable

/* ---------------- Kotlin DSL ---------------- */

class JgdtBindingsSpec {
    var nativesClass: String? = null
    var postLoadProperty: String? = null
    var postLoadMethod: String? = null
    var jniPrelude: String? = null
    var javaPrelude: String? = null
    var ffmPrelude: String? = null
    val functions = mutableListOf<BindingFnDsl>()

    fun fn(name: String, block: BindingFnDsl.() -> Unit) {
        functions += BindingFnDsl(name).apply(block)
    }

    internal fun toModel(): BindingsModel {
        val cls = requireNotNull(nativesClass) {
            "jgdtNative.bindings: nativesClass is required when functions are declared"
        }
        require(postLoadProperty == null || postLoadMethod != null) {
            "jgdtNative.bindings: postLoadMethod is required when postLoadProperty is set"
        }
        return BindingsModel(
            nativesClass = cls,
            postLoadProperty = postLoadProperty,
            postLoadMethod = postLoadMethod,
            jniPrelude = jniPrelude,
            javaPrelude = javaPrelude,
            ffmPrelude = ffmPrelude,
            functions = functions.map { it.toModel() },
        )
    }
}

class BindingFnDsl(private val name: String) {
    var c: String = ""
    var cWindows: String? = null
    var returns: BindReturn = BindReturn.VOID
    var critical: Boolean = false
    var jniBody: String? = null
    var ffmBody: String? = null
    var nullCheckReturn: String? = null
    var callOnOom: Boolean = false
    var cArgs: List<String>? = null
    var ffmArgs: List<String>? = null
    var ffmSig: List<BindType>? = null
    var ffmReturn: BindReturn? = null
    val params = mutableListOf<BindingParamModel>()

    fun param(
        name: String,
        type: BindType,
        nullable: Boolean = false,
        windowsType: BindType? = null,
        oomReturn: String? = null,
        marshal: ParamMarshal? = null,
    ) {
        params += BindingParamModel(name, type, nullable, windowsType, oomReturn, marshal)
    }

    internal fun toModel(): BindingFnModel {
        require(c.isNotEmpty()) { "jgdtNative.bindings: fn '$name' is missing c symbol" }
        val wantsWindows = params.any { it.windowsType != null }
        require(!wantsWindows || cWindows != null) {
            "jgdtNative.bindings: fn '$name' uses windowsType params but is missing cWindows"
        }
        return BindingFnModel(
            name = name,
            cSymbol = c,
            cSymbolWindows = cWindows,
            returns = returns,
            critical = critical,
            params = params.toList(),
            jniBody = jniBody,
            ffmBody = ffmBody,
            nullCheckReturn = nullCheckReturn,
            callOnOom = callOnOom,
            cArgs = cArgs,
            ffmArgs = ffmArgs,
            ffmSig = ffmSig,
            ffmReturn = ffmReturn,
        )
    }
}
