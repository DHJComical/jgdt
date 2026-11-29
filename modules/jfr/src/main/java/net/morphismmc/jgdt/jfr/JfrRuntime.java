package net.morphismmc.jgdt.jfr;

/**
 * Java 8 base runtime selector; replaced by {@code META-INF/versions/11} on Java 11+.
 */
final class JfrRuntime {

    private JfrRuntime() {}

    static Jfr get() {
        return NoOpJfr.INSTANCE;
    }
}
