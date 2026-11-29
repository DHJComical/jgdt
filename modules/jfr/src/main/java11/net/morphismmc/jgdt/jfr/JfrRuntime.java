package net.morphismmc.jgdt.jfr;

import jdk.jfr.FlightRecorder;

/**
 * Java 11+ runtime selector under {@code META-INF/versions/11}.
 */
final class JfrRuntime {

    private JfrRuntime() {}

    static Jfr get() {
        try {
            return FlightRecorder.isAvailable() ? ActiveJfr.INSTANCE : NoOpJfr.INSTANCE;
        } catch (Throwable t) {
            return NoOpJfr.INSTANCE;
        }
    }
}
