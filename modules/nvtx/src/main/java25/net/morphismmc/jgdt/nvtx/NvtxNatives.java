package net.morphismmc.jgdt.nvtx;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Java 25+ Panama FFM replacement for {@code NvtxNatives}, loaded from
 * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via
 * {@code SymbolLookup.libraryLookup} and all calls are critical downcalls.
 */
final class NvtxNatives {

    static final String LIBRARY_NAME = "jgdt_nvtx";
    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena SHARED_ARENA = Arena.ofAuto();
    private static final SymbolLookup LOOKUP = initLookup();
    private static final MethodHandle MH_SET_INJECTION_PATH =
            downcall("jgdt_nvtx_set_injection_path_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_RANGE_PUSH = downcall(
            "jgdt_nvtx_range_push_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_RANGE_POP =
            downcall("jgdt_nvtx_range_pop", FunctionDescriptor.of(ValueLayout.JAVA_INT));
    private static final MethodHandle MH_RANGE_START = downcall(
            "jgdt_nvtx_range_start_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_RANGE_END =
            downcall("jgdt_nvtx_range_end", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MARK = downcall(
            "jgdt_nvtx_mark_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_NAME_CATEGORY = downcall(
            "jgdt_nvtx_name_category_utf8", FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle MH_NAME_CURRENT_THREAD =
            downcall("jgdt_nvtx_name_current_thread_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_DOMAIN_CREATE =
            downcall("jgdt_nvtx_domain_create_utf8", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_DOMAIN_DESTROY =
            downcall("jgdt_nvtx_domain_destroy", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_DOMAIN_REGISTER_STRING = downcall(
            "jgdt_nvtx_domain_register_string_utf8",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_DOMAIN_RANGE_PUSH = downcall(
            "jgdt_nvtx_domain_range_push_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_RANGE_PUSH_REG = downcall(
            "jgdt_nvtx_domain_range_push_reg",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_RANGE_POP =
            downcall("jgdt_nvtx_domain_range_pop", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_DOMAIN_RANGE_START = downcall(
            "jgdt_nvtx_domain_range_start_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_RANGE_END = downcall(
            "jgdt_nvtx_domain_range_end", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_DOMAIN_MARK = downcall(
            "jgdt_nvtx_domain_mark_utf8",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_MARK_REG = downcall(
            "jgdt_nvtx_domain_mark_reg",
            FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_NAME_CATEGORY = downcall(
            "jgdt_nvtx_domain_name_category_utf8",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final boolean FFM_ACTIVE = allResolved(
            MH_SET_INJECTION_PATH,
            MH_RANGE_PUSH,
            MH_RANGE_POP,
            MH_RANGE_START,
            MH_RANGE_END,
            MH_MARK,
            MH_NAME_CATEGORY,
            MH_NAME_CURRENT_THREAD,
            MH_DOMAIN_CREATE,
            MH_DOMAIN_DESTROY,
            MH_DOMAIN_REGISTER_STRING,
            MH_DOMAIN_RANGE_PUSH,
            MH_DOMAIN_RANGE_PUSH_REG,
            MH_DOMAIN_RANGE_POP,
            MH_DOMAIN_RANGE_START,
            MH_DOMAIN_RANGE_END,
            MH_DOMAIN_MARK,
            MH_DOMAIN_MARK_REG,
            MH_DOMAIN_NAME_CATEGORY);
    private static volatile boolean injectionChecked;

    private NvtxNatives() {}

    private static SymbolLookup initLookup() {
        try {
            Path path = NativeLoader.resolveLibraryPath(LIBRARY_NAME);
            if (path != null) {
                return SymbolLookup.libraryLookup(path, Arena.global());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static MethodHandle downcall(String symbol, FunctionDescriptor descriptor) {
        if (LOOKUP == null) {
            return null;
        }
        Optional<MemorySegment> addr = LOOKUP.find(symbol);
        if (addr.isEmpty()) {
            return null;
        }
        return LINKER.downcallHandle(addr.get(), descriptor, Linker.Option.critical(false));
    }

    private static boolean allResolved(MethodHandle... handles) {
        for (MethodHandle handle : handles) {
            if (handle == null) {
                return false;
            }
        }
        return true;
    }

    static boolean ensureLoaded() {
        boolean ok = FFM_ACTIVE;
        if (ok && !injectionChecked) {
            injectionChecked = true;
            String override = System.getProperty(Nvtx.NVTX_PATH_PROPERTY);
            if (override != null && !override.trim().isEmpty()) {
                nativeSetInjectionPath(override.trim());
            }
        }
        return ok;
    }

    static boolean isFfmActive() {
        return FFM_ACTIVE;
    }

    static void nativeSetInjectionPath(String path) {
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_INJECTION_PATH.invokeExact(arena.allocateFrom(path));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeRangePush(String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            return (int) MH_RANGE_PUSH.invokeExact(msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeRangePop() {
        try {
            return (int) MH_RANGE_POP.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeRangeStart(String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            return (long) MH_RANGE_START.invokeExact(msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeRangeEnd(long rangeId) {
        try {
            MH_RANGE_END.invokeExact(rangeId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMark(String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            MH_MARK.invokeExact(msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeNameCategory(int category, String name) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment str = name != null ? arena.allocateFrom(name) : MemorySegment.NULL;
            MH_NAME_CATEGORY.invokeExact(category, str);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeNameCurrentThread(String name) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment str = name != null ? arena.allocateFrom(name) : MemorySegment.NULL;
            MH_NAME_CURRENT_THREAD.invokeExact(str);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeDomainCreate(String name) {
        Arena arena = SHARED_ARENA;
        try {
            return (long) MH_DOMAIN_CREATE.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDomainDestroy(long domainHandle) {
        try {
            MH_DOMAIN_DESTROY.invokeExact(domainHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeDomainRegisterString(long domainHandle, String str) {
        Arena arena = SHARED_ARENA;
        try {
            return (long) MH_DOMAIN_REGISTER_STRING.invokeExact(domainHandle, arena.allocateFrom(str));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeDomainRangePush(long domainHandle, String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            return (int) MH_DOMAIN_RANGE_PUSH.invokeExact(domainHandle, msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeDomainRangePushRegistered(long domainHandle, long strHandle, int argbColor, int category) {
        try {
            return (int) MH_DOMAIN_RANGE_PUSH_REG.invokeExact(domainHandle, strHandle, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static int nativeDomainRangePop(long domainHandle) {
        try {
            return (int) MH_DOMAIN_RANGE_POP.invokeExact(domainHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeDomainRangeStart(long domainHandle, String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            return (long) MH_DOMAIN_RANGE_START.invokeExact(domainHandle, msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDomainRangeEnd(long domainHandle, long rangeId) {
        try {
            MH_DOMAIN_RANGE_END.invokeExact(domainHandle, rangeId);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDomainMark(long domainHandle, String message, int argbColor, int category) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment msg = message != null ? arena.allocateFrom(message) : MemorySegment.NULL;
            MH_DOMAIN_MARK.invokeExact(domainHandle, msg, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDomainMarkRegistered(long domainHandle, long strHandle, int argbColor, int category) {
        try {
            MH_DOMAIN_MARK_REG.invokeExact(domainHandle, strHandle, argbColor, category);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDomainNameCategory(long domainHandle, int category, String name) {
        Arena arena = SHARED_ARENA;
        try {
            MemorySegment str = name != null ? arena.allocateFrom(name) : MemorySegment.NULL;
            MH_DOMAIN_NAME_CATEGORY.invokeExact(domainHandle, category, str);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
