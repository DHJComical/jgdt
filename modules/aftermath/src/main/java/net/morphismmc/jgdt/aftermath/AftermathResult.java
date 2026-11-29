package net.morphismmc.jgdt.aftermath;

/**
 * Result code returned by NVIDIA Nsight Aftermath API calls.
 *
 * <p>Note that Aftermath indicates success with {@code 0x1} ({@link #SUCCESS}), not {@code 0}.</p>
 */
public final class AftermathResult {

    public static final AftermathResult SUCCESS = new AftermathResult(0x1);
    public static final AftermathResult NOT_AVAILABLE = new AftermathResult(0x2);
    public static final AftermathResult FAIL = new AftermathResult(0xBAD00000);
    public static final AftermathResult FAIL_VERSION_MISMATCH = new AftermathResult(0xBAD00001);
    public static final AftermathResult FAIL_NOT_INITIALIZED = new AftermathResult(0xBAD00002);
    public static final AftermathResult FAIL_INVALID_ADAPTER = new AftermathResult(0xBAD00003);
    public static final AftermathResult FAIL_INVALID_PARAMETER = new AftermathResult(0xBAD00004);
    public static final AftermathResult FAIL_ALREADY_INITIALIZED = new AftermathResult(0xBAD00009);
    public static final AftermathResult FAIL_DRIVER_INIT_FAILED = new AftermathResult(0xBAD0000B);
    public static final AftermathResult FAIL_DRIVER_VERSION_NOT_SUPPORTED = new AftermathResult(0xBAD0000C);
    public static final AftermathResult FAIL_DISABLED = new AftermathResult(0xBAD00016);

    private final int code;

    private AftermathResult(int code) {
        this.code = code;
    }

    public static AftermathResult of(int code) {
        switch (code) {
            case 0x1:
                return SUCCESS;
            case 0x2:
                return NOT_AVAILABLE;
            case 0xBAD00000:
                return FAIL;
            case 0xBAD00001:
                return FAIL_VERSION_MISMATCH;
            case 0xBAD00002:
                return FAIL_NOT_INITIALIZED;
            case 0xBAD00003:
                return FAIL_INVALID_ADAPTER;
            case 0xBAD00004:
                return FAIL_INVALID_PARAMETER;
            case 0xBAD00009:
                return FAIL_ALREADY_INITIALIZED;
            case 0xBAD0000B:
                return FAIL_DRIVER_INIT_FAILED;
            case 0xBAD0000C:
                return FAIL_DRIVER_VERSION_NOT_SUPPORTED;
            case 0xBAD00016:
                return FAIL_DISABLED;
            default:
                return new AftermathResult(code);
        }
    }

    public boolean isSuccess() {
        return code == 0x1;
    }

    public int getCode() {
        return code;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AftermathResult)) {
            return false;
        }
        return code == ((AftermathResult) obj).code;
    }

    @Override
    public int hashCode() {
        return code;
    }

    @Override
    public String toString() {
        if (code == 0x1) {
            return "SUCCESS(0x1)";
        }
        if (code == 0x2) {
            return "NOT_AVAILABLE(0x2)";
        }
        return "AftermathResult(0x" + Integer.toHexString(code).toUpperCase() + ")";
    }
}
