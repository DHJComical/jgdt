package net.morphismmc.jgdt.renderdoc;

/**
 * Magic constants defined by {@code renderdoc_app.h}.
 */
public final class RenderDocConstants {

    /**
     * Truncated 64-bit magic value for shader debug path Vulkan tags ({@code RENDERDOC_ShaderDebugMagicValue_truncated}).
     */
    public static final long SHADER_DEBUG_MAGIC_TRUNCATED = 0x48656670eab25520L;

    /**
     * Magic helper value for Vulkan user tags identifying dispatchable API objects ({@code RENDERDOC_APIObjectAnnotationHelper}).
     */
    public static final long API_OBJECT_ANNOTATION_HELPER = 0xfbb3b337b664d0adL;

    private RenderDocConstants() {}
}
