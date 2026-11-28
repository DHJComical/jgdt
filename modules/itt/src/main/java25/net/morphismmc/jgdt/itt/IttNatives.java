package net.morphismmc.jgdt.itt;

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
 * Java 25+ Panama FFM replacement for {@code IttNatives}, loaded from
 * {@code META-INF/versions/25}. Uses no JNI: the native library is loaded via
 * {@code SymbolLookup.libraryLookup} and all calls are critical downcalls.
 */
final class IttNatives {

    static final String LIBRARY_NAME = "jgdt_itt";
    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena SHARED_ARENA = Arena.ofAuto();
    private static final SymbolLookup LOOKUP = initLookup();
    private static final MethodHandle MH_SET_COLLECTOR_PATH =
            downcall("jgdt_itt_set_collector_path_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_DOMAIN_CREATE =
            downcall("jgdt_itt_domain_create_utf8", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_DOMAIN_SET_ENABLED = downcall(
            "jgdt_itt_domain_set_enabled", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_DOMAIN_IS_ENABLED =
            downcall("jgdt_itt_domain_is_enabled", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_STRING_HANDLE_CREATE = downcall(
            "jgdt_itt_string_handle_create_utf8", FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
    private static final MethodHandle MH_TASK_BEGIN =
            downcall("jgdt_itt_task_begin", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_TASK_END =
            downcall("jgdt_itt_task_end", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_BEGIN =
            downcall("jgdt_itt_frame_begin", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_FRAME_END =
            downcall("jgdt_itt_frame_end", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_MARKER = downcall(
            "jgdt_itt_marker",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_COUNTER_CREATE = downcall(
            "jgdt_itt_counter_create_utf8",
            FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle MH_COUNTER_SET_LONG = downcall(
            "jgdt_itt_counter_set_long", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_COUNTER_SET_DOUBLE = downcall(
            "jgdt_itt_counter_set_double", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_DOUBLE));
    private static final MethodHandle MH_COUNTER_INC_DELTA = downcall(
            "jgdt_itt_counter_inc_delta", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_COUNTER_DEC_DELTA = downcall(
            "jgdt_itt_counter_dec_delta", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_COUNTER_DESTROY =
            downcall("jgdt_itt_counter_destroy", FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG));
    private static final MethodHandle MH_THREAD_SET_NAME =
            downcall("jgdt_itt_thread_set_name_utf8", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    private static final MethodHandle MH_PAUSE = downcall("jgdt_itt_pause", FunctionDescriptor.ofVoid());
    private static final MethodHandle MH_RESUME = downcall("jgdt_itt_resume", FunctionDescriptor.ofVoid());
    private static final MethodHandle MH_DETACH = downcall("jgdt_itt_detach", FunctionDescriptor.ofVoid());
    private static final boolean FFM_ACTIVE = allResolved(
            MH_SET_COLLECTOR_PATH,
            MH_DOMAIN_CREATE,
            MH_DOMAIN_SET_ENABLED,
            MH_DOMAIN_IS_ENABLED,
            MH_STRING_HANDLE_CREATE,
            MH_TASK_BEGIN,
            MH_TASK_END,
            MH_FRAME_BEGIN,
            MH_FRAME_END,
            MH_MARKER,
            MH_COUNTER_CREATE,
            MH_COUNTER_SET_LONG,
            MH_COUNTER_SET_DOUBLE,
            MH_COUNTER_INC_DELTA,
            MH_COUNTER_DEC_DELTA,
            MH_COUNTER_DESTROY,
            MH_THREAD_SET_NAME,
            MH_PAUSE,
            MH_RESUME,
            MH_DETACH);
    private static volatile boolean collectorPathChecked;

    private IttNatives() {}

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
        if (ok && !collectorPathChecked) {
            collectorPathChecked = true;
            String override = System.getProperty(Itt.ITT_PATH_PROPERTY);
            if (override != null && !override.trim().isEmpty()) {
                nativeSetCollectorPath(override.trim());
            }
        }
        return ok;
    }

    static boolean isFfmActive() {
        return FFM_ACTIVE;
    }

    static void nativeSetCollectorPath(String path) {
        Arena arena = SHARED_ARENA;
        try {
            MH_SET_COLLECTOR_PATH.invokeExact(arena.allocateFrom(path));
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

    static void nativeDomainSetEnabled(long domainHandle, boolean enabled) {
        try {
            MH_DOMAIN_SET_ENABLED.invokeExact(domainHandle, enabled ? 1 : 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean nativeDomainIsEnabled(long domainHandle) {
        try {
            return ((int) MH_DOMAIN_IS_ENABLED.invokeExact(domainHandle)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeStringHandleCreate(String value) {
        Arena arena = SHARED_ARENA;
        try {
            return (long) MH_STRING_HANDLE_CREATE.invokeExact(arena.allocateFrom(value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeTaskBegin(long domainHandle, long stringHandle) {
        try {
            MH_TASK_BEGIN.invokeExact(domainHandle, stringHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeTaskEnd(long domainHandle) {
        try {
            MH_TASK_END.invokeExact(domainHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameBegin(long domainHandle) {
        try {
            MH_FRAME_BEGIN.invokeExact(domainHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeFrameEnd(long domainHandle) {
        try {
            MH_FRAME_END.invokeExact(domainHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeMarker(long domainHandle, long stringHandle, int scope) {
        try {
            MH_MARKER.invokeExact(domainHandle, stringHandle, scope);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static long nativeCounterCreate(String name, String domainName, int metadataType) {
        Arena arena = SHARED_ARENA;
        try {
            return (long) MH_COUNTER_CREATE.invokeExact(
                    arena.allocateFrom(name), arena.allocateFrom(domainName), metadataType);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeCounterSetLong(long counterHandle, long value) {
        try {
            MH_COUNTER_SET_LONG.invokeExact(counterHandle, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeCounterSetDouble(long counterHandle, double value) {
        try {
            MH_COUNTER_SET_DOUBLE.invokeExact(counterHandle, value);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeCounterIncDelta(long counterHandle, long delta) {
        try {
            MH_COUNTER_INC_DELTA.invokeExact(counterHandle, delta);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeCounterDecDelta(long counterHandle, long delta) {
        try {
            MH_COUNTER_DEC_DELTA.invokeExact(counterHandle, delta);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeCounterDestroy(long counterHandle) {
        try {
            MH_COUNTER_DESTROY.invokeExact(counterHandle);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeThreadSetName(String name) {
        Arena arena = SHARED_ARENA;
        try {
            MH_THREAD_SET_NAME.invokeExact(arena.allocateFrom(name));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativePause() {
        try {
            MH_PAUSE.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeResume() {
        try {
            MH_RESUME.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static void nativeDetach() {
        try {
            MH_DETACH.invokeExact();
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
