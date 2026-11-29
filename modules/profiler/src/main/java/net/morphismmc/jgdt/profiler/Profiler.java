package net.morphismmc.jgdt.profiler;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Optional unified profiling facade dispatching zones, marks, frame boundaries, plots, and
 * thread names across all active backends. Backends are provided by the jgdt modules
 * themselves ({@code jgdt-tracy}, {@code jgdt-nvtx}, {@code jgdt-itt}, {@code jgdt-pix},
 * {@code jgdt-signpost}, {@code jgdt-jfr})
 * and auto-discovered via {@link ServiceLoader}; custom backends can be registered
 * through {@link #registerBackend(ProfilerBackend)}.
 *
 * <p>Note: class initialization probes every discovered backend's {@link ProfilerBackend#isAvailable()},
 * which loads that backend's native library.</p>
 */
public final class Profiler {

    public static final String BACKENDS_PROPERTY = "jgdt.profiler.backends";

    private static final CopyOnWriteArrayList<ProfilerBackend> BACKENDS = new CopyOnWriteArrayList<ProfilerBackend>();

    static {
        reloadAutoBackends();
    }

    private Profiler() {}

    public static synchronized void reloadAutoBackends() {
        BACKENDS.clear();
        String spec = System.getProperty(BACKENDS_PROPERTY, "auto").trim().toLowerCase(Locale.ROOT);
        if ("none".equals(spec) || spec.isEmpty()) {
            return;
        }

        List<ProfilerBackend> discovered = discoverProviders();
        if ("auto".equals(spec)) {
            for (int i = 0; i < discovered.size(); i++) {
                ProfilerBackend backend = discovered.get(i);
                if (isUsable(backend)) {
                    BACKENDS.add(backend);
                }
            }
            return;
        }

        String[] parts = spec.split(",");
        for (int i = 0; i < parts.length; i++) {
            String name = parts[i].trim();
            if (name.isEmpty()) {
                continue;
            }
            for (int j = 0; j < discovered.size(); j++) {
                ProfilerBackend backend = discovered.get(j);
                if (name.equals(backend.getName()) && isUsable(backend)) {
                    BACKENDS.add(backend);
                    break;
                }
            }
        }
    }

    private static List<ProfilerBackend> discoverProviders() {
        List<ProfilerBackend> providers = new ArrayList<ProfilerBackend>();
        try {
            ServiceLoader<ProfilerBackend> loader =
                    ServiceLoader.load(ProfilerBackend.class, ProfilerBackend.class.getClassLoader());
            java.util.Iterator<ProfilerBackend> it = loader.iterator();
            while (it.hasNext()) {
                try {
                    providers.add(it.next());
                } catch (Throwable ignored) {
                    // One broken provider must not hide the remaining backends;
                    // ServiceLoader consumes the failed name, so iteration still progresses.
                }
            }
        } catch (Throwable ignored) {
            // Unreadable service configuration: return whatever was discovered so far.
        }
        return providers;
    }

    private static boolean isUsable(ProfilerBackend backend) {
        try {
            return backend.isAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void registerBackend(ProfilerBackend backend) {
        Objects.requireNonNull(backend, "backend");
        BACKENDS.addIfAbsent(backend);
    }

    public static void unregisterBackend(ProfilerBackend backend) {
        if (backend != null) {
            BACKENDS.remove(backend);
        }
    }

    public static void unregisterBackend(String name) {
        if (name == null) {
            return;
        }
        for (ProfilerBackend b : BACKENDS) {
            if (name.equals(b.getName())) {
                BACKENDS.remove(b);
            }
        }
    }

    public static List<ProfilerBackend> getActiveBackends() {
        return Collections.unmodifiableList(new ArrayList<ProfilerBackend>(BACKENDS));
    }

    public static ProfileScope zone(String name) {
        return zone(name, 0);
    }

    public static ProfileScope zone(String name, int argbColor) {
        if (name == null || BACKENDS.isEmpty()) {
            return ProfileScope.NO_OP;
        }
        ProfilerBackend[] snapshot = BACKENDS.toArray(new ProfilerBackend[0]);
        if (snapshot.length == 0) {
            return ProfileScope.NO_OP;
        }
        if (snapshot.length == 1) {
            ProfilerBackend b = snapshot[0];
            return new ProfileScope(b, b.pushZone(name, argbColor), null, null);
        }
        Object[] tokens = new Object[snapshot.length];
        for (int i = 0; i < snapshot.length; i++) {
            try {
                tokens[i] = snapshot[i].pushZone(name, argbColor);
            } catch (RuntimeException e) {
                // Roll back backends that already pushed so their zone stacks
                // stay balanced; backends push in order so pop in reverse.
                for (int j = i - 1; j >= 0; j--) {
                    try {
                        snapshot[j].popZone(tokens[j]);
                    } catch (RuntimeException ignored) {
                    }
                }
                throw e;
            }
        }
        return new ProfileScope(null, null, snapshot, tokens);
    }

    public static void mark(String name) {
        mark(name, 0);
    }

    public static void mark(String name, int argbColor) {
        if (name == null) {
            return;
        }
        for (ProfilerBackend backend : BACKENDS) {
            backend.mark(name, argbColor);
        }
    }

    public static void frameMark() {
        for (ProfilerBackend backend : BACKENDS) {
            backend.frameMark();
        }
    }

    public static void plot(String name, double value) {
        if (name == null) {
            return;
        }
        for (ProfilerBackend backend : BACKENDS) {
            backend.plot(name, value);
        }
    }

    public static void plot(String name, long value) {
        if (name == null) {
            return;
        }
        for (ProfilerBackend backend : BACKENDS) {
            backend.plot(name, value);
        }
    }

    public static void setThreadName(String name) {
        if (name == null) {
            return;
        }
        for (ProfilerBackend backend : BACKENDS) {
            backend.setThreadName(name);
        }
    }
}
