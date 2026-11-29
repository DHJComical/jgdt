package net.morphismmc.jgdt.signpost;

import java.util.Objects;

/**
 * Java 8+ bindings for Apple {@code os_signpost} / {@code os_log} (Xcode Instruments Points of
 * Interest and System Trace).
 *
 * <p>On non-macOS platforms, all entry points return a safe no-op instance
 * ({@link #isAvailable()} == {@code false}) instead of throwing {@link UnsatisfiedLinkError}.</p>
 */
public interface Signpost extends AutoCloseable {

    String SUBSYSTEM_PROPERTY = "jgdt.signpost.subsystem";
    String CATEGORY_PROPERTY = "jgdt.signpost.category";
    String DEFAULT_SUBSYSTEM = "net.morphismmc.jgdt";
    String POINTS_OF_INTEREST_CATEGORY = "PointsOfInterest";

    long INVALID_ID = 0L;
    long EXCLUSIVE_ID = 0xEEEEB0B5B2B2EEEEL;

    int KIND_ZONE = 0;
    int KIND_MARK = 1;
    int KIND_FRAME = 2;
    int KIND_PLOT = 3;

    /**
     * Returns the shared default {@link Signpost} log configured via
     * {@value #SUBSYSTEM_PROPERTY} and {@value #CATEGORY_PROPERTY}
     * (defaulting to {@value #DEFAULT_SUBSYSTEM} and {@value #POINTS_OF_INTEREST_CATEGORY}).
     *
     * <p>Calling {@link #close()} on the shared default log is a no-op.</p>
     */
    static Signpost defaultLog() {
        return SignpostDefaults.getDefault();
    }

    /**
     * Creates a dedicated {@code os_log_t} signpost log handle for the given subsystem and
     * category. Callers should {@link #close()} owned handles when no longer needed.
     */
    static Signpost create(String subsystem, String category) {
        Objects.requireNonNull(subsystem, "subsystem");
        Objects.requireNonNull(category, "category");
        if (!SignpostNatives.ensureLoaded() || !SignpostNatives.nativeIsAvailable()) {
            return NoOpSignpost.INSTANCE;
        }
        long handle = SignpostNatives.nativeCreateLog(subsystem, category);
        return handle != 0L ? new ActiveSignpost(handle, true) : NoOpSignpost.INSTANCE;
    }

    /**
     * Creates an owned signpost log targeting Apple's {@value #POINTS_OF_INTEREST_CATEGORY}
     * Instruments track under the given subsystem.
     */
    static Signpost pointsOfInterest(String subsystem) {
        return create(subsystem, POINTS_OF_INTEREST_CATEGORY);
    }

    /**
     * Returns the shared no-op {@link Signpost} singleton.
     */
    static Signpost noOp() {
        return NoOpSignpost.INSTANCE;
    }

    /**
     * Returns {@code true} when JNI has been replaced by the Java 25+ Panama FFM variant.
     */
    static boolean isFfmActive() {
        return SignpostNatives.ensureLoaded() && SignpostNatives.isFfmActive();
    }

    boolean isAvailable();

    boolean isEnabled();

    long generateId();

    long makeId(long pointer);

    void beginInterval(long id, String message);

    void endInterval(long id, String message);

    default void endInterval(long id) {
        endInterval(id, null);
    }

    SignpostIntervalScope interval(String message);

    void emitEvent(long id, String message);

    default void emitEvent(String message) {
        emitEvent(EXCLUSIVE_ID, message);
    }

    void frameMark();

    void plot(String name, double value);

    void plot(String name, long value);

    @Override
    void close();
}
