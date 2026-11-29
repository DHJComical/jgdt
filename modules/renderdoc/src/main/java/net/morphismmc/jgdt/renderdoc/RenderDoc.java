package net.morphismmc.jgdt.renderdoc;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Java 8+ binding to the RenderDoc In-Application API (supporting up to RenderDoc API 1.6/1.7).
 *
 * <p>When RenderDoc is not injected or not available on the current platform, entry points return
 * a safe no-op instance ({@link #isAvailable()} == {@code false}) instead of throwing
 * {@link UnsatisfiedLinkError}.</p>
 */
public interface RenderDoc {

    /**
     * System property checked by {@link #load()} for an explicit RenderDoc library or directory path.
     */
    String RENDERDOC_PATH_PROPERTY = "jgdt.renderdoc.path";

    /**
     * Environment variable checked by {@link #load()} for an explicit RenderDoc library or directory path.
     */
    String RENDERDOC_PATH_ENV = "RENDERDOC_PATH";

    /**
     * Secondary environment variable checked by {@link #load()}.
     */
    String JGDT_RENDERDOC_PATH_ENV = "JGDT_RENDERDOC_PATH";

    /**
     * Passively detects an already-injected RenderDoc module in the current process.
     * Does not load RenderDoc if it is not already present.
     *
     * @return an active {@link RenderDoc} instance, or a no-op instance if unavailable.
     */
    static RenderDoc attach() {
        if (!RenderDocNatives.ensureLoaded()) {
            return NoOpRenderDoc.INSTANCE;
        }
        long handle = RenderDocNatives.nativeAttach();
        return handle != 0L ? new ActiveRenderDoc(handle) : NoOpRenderDoc.INSTANCE;
    }

    /**
     * Actively discovers and loads RenderDoc into the current process if not already attached.
     * Searches {@code -Djgdt.renderdoc.path}, {@code JGDT_RENDERDOC_PATH}, {@code RENDERDOC_PATH},
     * OS registry entries (Windows), and standard installation directories.
     *
     * <p>Must be called before creating any graphics device or OpenGL/Vulkan context.</p>
     *
     * @return an active {@link RenderDoc} instance, or a no-op instance if discovery fails.
     */
    static RenderDoc load() {
        if (!RenderDocNatives.ensureLoaded()) {
            return NoOpRenderDoc.INSTANCE;
        }
        long attached = RenderDocNatives.nativeAttach();
        if (attached != 0L) {
            return new ActiveRenderDoc(attached);
        }

        String candidate = System.getProperty(RENDERDOC_PATH_PROPERTY);
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(JGDT_RENDERDOC_PATH_ENV);
        }
        if (candidate == null || candidate.trim().isEmpty()) {
            candidate = System.getenv(RENDERDOC_PATH_ENV);
        }
        if (candidate != null && !candidate.trim().isEmpty()) {
            long handle = RenderDocNatives.nativeLoadPath(candidate.trim());
            if (handle != 0L) {
                return new ActiveRenderDoc(handle);
            }
        }

        long handle = RenderDocNatives.nativeLoadDefault();
        return handle != 0L ? new ActiveRenderDoc(handle) : NoOpRenderDoc.INSTANCE;
    }

    /**
     * Actively loads RenderDoc from an explicit library file or installation directory.
     *
     * @param libraryOrDir path to {@code renderdoc.dll}/{@code librenderdoc.so} or its parent directory.
     * @return an active {@link RenderDoc} instance, or a no-op instance if loading fails.
     */
    static RenderDoc load(Path libraryOrDir) {
        Objects.requireNonNull(libraryOrDir, "libraryOrDir");
        if (!RenderDocNatives.ensureLoaded()) {
            return NoOpRenderDoc.INSTANCE;
        }
        long handle =
                RenderDocNatives.nativeLoadPath(libraryOrDir.toAbsolutePath().toString());
        return handle != 0L ? new ActiveRenderDoc(handle) : NoOpRenderDoc.INSTANCE;
    }

    /**
     * Sets {@code ENABLE_VULKAN_RENDERDOC_CAPTURE=1} in the native process environment so the
     * RenderDoc Vulkan implicit layer activates when {@code vkCreateInstance} is called.
     *
     * @return {@code true} if the environment variable was updated successfully.
     */
    static boolean enableVulkanImplicitLayer() {
        if (!RenderDocNatives.ensureLoaded()) {
            return false;
        }
        return RenderDocNatives.nativeEnableVulkanImplicitLayer();
    }

    /**
     * Extracts the RenderDoc {@code RENDERDOC_DevicePointer} from a native {@code VkInstance} handle.
     *
     * @param vkInstance native {@code VkInstance} pointer address.
     * @return device pointer suitable for {@link #startFrameCapture(long, long)} and related methods,
     * or {@code 0L} if unavailable or {@code vkInstance == 0}.
     */
    static long devicePointerFromVkInstance(long vkInstance) {
        if (vkInstance == 0L || !RenderDocNatives.ensureLoaded()) {
            return 0L;
        }
        return RenderDocNatives.nativeDevicePointerFromVkInstance(vkInstance);
    }

    /**
     * Returns the shared no-op {@link RenderDoc} singleton.
     */
    static RenderDoc noOp() {
        return NoOpRenderDoc.INSTANCE;
    }

    /**
     * Returns {@code true} when JNI has been fully replaced by the Java 25+ Panama FFM variant.
     */
    static boolean isFfmActive() {
        return RenderDocNatives.ensureLoaded() && RenderDocNatives.isFfmActive();
    }

    /**
     * Returns {@code true} if backed by an active RenderDoc instance.
     */
    boolean isAvailable();

    /**
     * Returns the negotiated RenderDoc API version, or {@link ApiVersion#NONE} when unavailable.
     */
    ApiVersion getApiVersion();

    boolean setCaptureOptionU32(CaptureOption option, int value);

    boolean setCaptureOptionF32(CaptureOption option, float value);

    int getCaptureOptionU32(CaptureOption option);

    float getCaptureOptionF32(CaptureOption option);

    void setFocusToggleKeys(InputButton... keys);

    void setCaptureKeys(InputButton... keys);

    int getOverlayBits();

    void maskOverlayBits(int andMask, int orMask);

    void removeHooks();

    void unloadCrashHandler();

    String getCaptureFilePathTemplate();

    void setCaptureFilePathTemplate(String pathTemplate);

    int getNumCaptures();

    Optional<CaptureInfo> getCapture(int index);

    void setCaptureFileComments(String filePath, String comments);

    boolean isTargetControlConnected();

    int launchReplayUI(boolean connectTargetControl, String cmdline);

    default int launchReplayUI(boolean connectTargetControl) {
        return launchReplayUI(connectTargetControl, null);
    }

    boolean showReplayUI();

    void setActiveWindow(long devicePointer, long windowHandle);

    void triggerCapture();

    void triggerMultiFrameCapture(int numFrames);

    void startFrameCapture(long devicePointer, long windowHandle);

    default void startFrameCapture() {
        startFrameCapture(0L, 0L);
    }

    boolean isFrameCapturing();

    boolean endFrameCapture(long devicePointer, long windowHandle);

    default boolean endFrameCapture() {
        return endFrameCapture(0L, 0L);
    }

    boolean discardFrameCapture(long devicePointer, long windowHandle);

    default boolean discardFrameCapture() {
        return discardFrameCapture(0L, 0L);
    }

    void setCaptureTitle(String title);

    default CaptureScope captureFrame(long devicePointer, long windowHandle) {
        return new CaptureScope(this, devicePointer, windowHandle);
    }

    default CaptureScope captureFrame() {
        return captureFrame(0L, 0L);
    }

    // ---- RenderDoc API 1.7.0 Annotations ----

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, String value);

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, boolean value);

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, int value);

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, long value);

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, float value);

    AnnotationResult setObjectAnnotation(long devicePointer, long objectPtr, String key, double value);

    AnnotationResult clearObjectAnnotation(long devicePointer, long objectPtr, String key);

    AnnotationResult setGLObjectAnnotation(long devicePointer, int glIdentifier, int glName, String key, String value);

    AnnotationResult clearGLObjectAnnotation(long devicePointer, int glIdentifier, int glName, String key);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, String value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, boolean value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, int value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, long value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, float value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, double value);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, float... vector);

    AnnotationResult setCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key, int... vector);

    AnnotationResult clearCommandAnnotation(long devicePointer, long queueOrCommandBuffer, String key);
}
