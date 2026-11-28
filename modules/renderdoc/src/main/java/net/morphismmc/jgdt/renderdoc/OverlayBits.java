package net.morphismmc.jgdt.renderdoc;

/**
 * Bitmask flags defined by {@code RENDERDOC_OverlayBits}.
 */
public final class OverlayBits {

    public static final int ENABLED = 0x1;
    public static final int FRAME_RATE = 0x2;
    public static final int FRAME_NUMBER = 0x4;
    public static final int CAPTURE_LIST = 0x8;

    public static final int DEFAULT = ENABLED | FRAME_RATE | FRAME_NUMBER | CAPTURE_LIST;
    public static final int ALL = 0x7ffffff;
    public static final int NONE = 0;

    private OverlayBits() {}
}
