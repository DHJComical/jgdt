package net.morphismmc.jgdt.tracy;

/**
 * Log severity levels matching {@code TracyMessageSeverity} in {@code TracyC.h}.
 */
public enum MessageSeverity {
    TRACE(0),
    DEBUG(1),
    INFO(2),
    WARNING(3),
    ERROR(4),
    FATAL(5);

    private final int nativeValue;

    MessageSeverity(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public int nativeValue() {
        return nativeValue;
    }
}
