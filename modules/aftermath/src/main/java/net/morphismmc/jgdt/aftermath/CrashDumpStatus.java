package net.morphismmc.jgdt.aftermath;

/**
 * Asynchronous GPU crash dump generation status reported by {@code GFSDK_Aftermath_GetCrashDumpStatus}.
 */
public enum CrashDumpStatus {
    NOT_STARTED(0),
    COLLECTING_DATA(1),
    COLLECTING_DATA_FAILED(2),
    INVOKING_CALLBACK(3),
    FINISHED(4),
    UNKNOWN(5);

    private final int code;

    CrashDumpStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public boolean isTerminal() {
        return this == COLLECTING_DATA_FAILED || this == FINISHED;
    }

    public static CrashDumpStatus fromCode(int code) {
        for (CrashDumpStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return UNKNOWN;
    }
}
