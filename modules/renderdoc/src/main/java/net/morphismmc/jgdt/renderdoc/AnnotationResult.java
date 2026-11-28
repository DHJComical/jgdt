package net.morphismmc.jgdt.renderdoc;

/**
 * Result codes returned by RenderDoc API 1.7.0 annotation methods
 * ({@code SetObjectAnnotation} and {@code SetCommandAnnotation}).
 */
public enum AnnotationResult {
    SUCCESS(0),
    INVALID_DEVICE(1),
    UNSUPPORTED(2),
    INVALID_ARGUMENT(3);

    private final int nativeCode;

    AnnotationResult(int nativeCode) {
        this.nativeCode = nativeCode;
    }

    public static AnnotationResult fromNativeCode(int code) {
        for (AnnotationResult r : values()) {
            if (r.nativeCode == code) {
                return r;
            }
        }
        return INVALID_ARGUMENT;
    }

    public int nativeCode() {
        return nativeCode;
    }
}
