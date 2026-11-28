package net.morphismmc.jgdt.renderdoc;

/**
 * Capture options defined by {@code RENDERDOC_CaptureOption}.
 */
public enum CaptureOption {
    ALLOW_VSYNC(0),
    ALLOW_FULLSCREEN(1),
    API_VALIDATION(2),
    CAPTURE_CALLSTACKS(3),
    CAPTURE_CALLSTACKS_ONLY_ACTIONS(4),
    DELAY_FOR_DEBUGGER(5),
    VERIFY_BUFFER_ACCESS(6),
    HOOK_INTO_CHILDREN(7),
    REF_ALL_RESOURCES(8),
    @Deprecated
    SAVE_ALL_INITIALS(9),
    CAPTURE_ALL_CMD_LISTS(10),
    DEBUG_OUTPUT_MUTE(11),
    ALLOW_UNSUPPORTED_VENDOR_EXTENSIONS(12),
    SOFT_MEMORY_LIMIT(13);

    private final int nativeValue;

    CaptureOption(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public static CaptureOption fromNativeValue(int nativeValue) {
        for (CaptureOption option : values()) {
            if (option.nativeValue == nativeValue) {
                return option;
            }
        }
        throw new IllegalArgumentException("Unknown CaptureOption native value: " + nativeValue);
    }

    public int nativeValue() {
        return nativeValue;
    }
}
