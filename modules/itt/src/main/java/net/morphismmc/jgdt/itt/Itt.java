package net.morphismmc.jgdt.itt;

import java.util.Objects;

/**
 * Java 8+ bindings for Intel Instrumentation and Tracing Technology (ITT) for VTune Profiler and Intel GPA.
 */
public final class Itt {

    /**
     * System property specifying a custom ITT collector library path ({@code INTEL_LIBITTNOTIFY64}).
     */
    public static final String ITT_PATH_PROPERTY = "jgdt.itt.path";

    private Itt() {}

    public static boolean isAvailable() {
        return IttNatives.ensureLoaded();
    }

    public static boolean isFfmActive() {
        return IttNatives.ensureLoaded() && IttNatives.isFfmActive();
    }

    public static IttDomain domain(String name) {
        Objects.requireNonNull(name, "name");
        if (!IttNatives.ensureLoaded()) {
            return new IttDomain(name, 0L);
        }
        return new IttDomain(name, IttNatives.nativeDomainCreate(name));
    }

    public static IttCounter counter(String name, String domainName, IttCounterType type) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(domainName, "domainName");
        Objects.requireNonNull(type, "type");
        if (!IttNatives.ensureLoaded()) {
            return new IttCounter(0L, type);
        }
        return new IttCounter(IttNatives.nativeCounterCreate(name, domainName, type.nativeValue()), type);
    }

    public static void setThreadName(String name) {
        if (name != null && IttNatives.ensureLoaded()) {
            IttNatives.nativeThreadSetName(name);
        }
    }

    public static void pauseCollection() {
        if (IttNatives.ensureLoaded()) {
            IttNatives.nativePause();
        }
    }

    public static void resumeCollection() {
        if (IttNatives.ensureLoaded()) {
            IttNatives.nativeResume();
        }
    }

    public static void detachCollection() {
        if (IttNatives.ensureLoaded()) {
            IttNatives.nativeDetach();
        }
    }
}
