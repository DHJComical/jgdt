package net.morphismmc.jgdt.aftermath;

/**
 * Flag and key constants matching NVIDIA Nsight Aftermath's C ABI bitmasks and description keys.
 */
public final class AftermathFlags {

    private AftermathFlags() {}

    public static final int WATCHED_API_NONE = 0;
    public static final int WATCHED_API_DX = 1 << 0;
    public static final int WATCHED_API_VULKAN = 1 << 1;

    public static final int CRASH_DUMP_FEATURE_DEFAULT = 0;
    public static final int CRASH_DUMP_FEATURE_DEFER_DEBUG_INFO_CALLBACKS = 1 << 0;

    public static final int DX12_FEATURE_MINIMUM = 0;
    public static final int DX12_FEATURE_ENABLE_MARKERS = 1 << 0;
    public static final int DX12_FEATURE_ENABLE_RESOURCE_TRACKING = 1 << 1;
    public static final int DX12_FEATURE_GENERATE_SHADER_DEBUG_INFO = 1 << 3;
    public static final int DX12_FEATURE_ENABLE_SHADER_ERROR_REPORTING = 1 << 4;
    public static final int DX12_FEATURE_CALL_STACK_CAPTURING = 0x40000000;

    public static final int DECODER_BASE_INFO = 0x1;
    public static final int DECODER_DEVICE_INFO = 0x2;
    public static final int DECODER_OS_INFO = 0x4;
    public static final int DECODER_DISPLAY_DRIVER_INFO = 0x8;
    public static final int DECODER_GPU_INFO = 0x10;
    public static final int DECODER_PAGE_FAULT_INFO = 0x20;
    public static final int DECODER_SHADER_INFO = 0x40;
    public static final int DECODER_WARP_STATE_INFO = 0x80;
    public static final int DECODER_SHADER_MAPPING_INFO = 0x100;
    public static final int DECODER_EVENT_MARKER_INFO = 0x200;
    public static final int DECODER_CALL_STACK_INFO = 0x400;
    public static final int DECODER_DESCRIPTION_INFO = 0x800;
    public static final int DECODER_FAULTED_WARP_INFO = 0x1000;
    public static final int DECODER_FINGERPRINT_INFO = 0x2000;
    public static final int DECODER_ALL_INFO = 0x3FFF;

    public static final int FORMATTER_NONE = 0;
    public static final int FORMATTER_CONDENSED_OUTPUT = 1 << 0;
    public static final int FORMATTER_UTF8_OUTPUT = 1 << 1;

    public static final int DESC_KEY_APPLICATION_NAME = 0x00000001;
    public static final int DESC_KEY_APPLICATION_VERSION = 0x00000002;
    public static final int DESC_KEY_USER_DEFINED = 0x00010000;
}
