package net.morphismmc.jgdt.nvtx;

/**
 * Helper methods and common ARGB color constants for NVTX3 annotations.
 */
public final class NvtxColors {

    public static final int NONE = 0x00000000;
    public static final int RED = 0xFFFF3B30;
    public static final int GREEN = 0xFF34C759;
    public static final int BLUE = 0xFF007AFF;
    public static final int YELLOW = 0xFFFFCC00;
    public static final int CYAN = 0xFF32ADE6;
    public static final int MAGENTA = 0xFFAF52DE;
    public static final int ORANGE = 0xFFFF9500;
    public static final int WHITE = 0xFFFFFFFF;

    private NvtxColors() {}

    public static int argb(int alpha, int red, int green, int blue) {
        return ((alpha & 0xFF) << 24) | ((red & 0xFF) << 16) | ((green & 0xFF) << 8) | (blue & 0xFF);
    }

    public static int rgb(int red, int green, int blue) {
        return argb(0xFF, red, green, blue);
    }
}
