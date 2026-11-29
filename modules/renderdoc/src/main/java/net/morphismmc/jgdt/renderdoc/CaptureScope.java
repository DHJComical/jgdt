package net.morphismmc.jgdt.renderdoc;

import java.util.Objects;

/**
 * Try-with-resources scope managing a RenderDoc frame capture between
 * {@link RenderDoc#startFrameCapture(long, long)} and {@link RenderDoc#endFrameCapture(long, long)}
 * (or {@link RenderDoc#discardFrameCapture(long, long)}).
 */
public final class CaptureScope implements AutoCloseable {

    private final RenderDoc renderDoc;
    private final long devicePointer;
    private final long windowHandle;

    private boolean closed;
    private boolean discarded;
    private boolean succeeded;

    CaptureScope(RenderDoc renderDoc, long devicePointer, long windowHandle) {
        this.renderDoc = Objects.requireNonNull(renderDoc, "renderDoc");
        this.devicePointer = devicePointer;
        this.windowHandle = windowHandle;
        this.renderDoc.startFrameCapture(devicePointer, windowHandle);
    }

    /**
     * Sets a custom title for this capture (RenderDoc API 1.6.0+).
     */
    public CaptureScope setTitle(String title) {
        if (!closed && title != null) {
            renderDoc.setCaptureTitle(title);
        }
        return this;
    }

    /**
     * Discards the ongoing capture without saving it to disk.
     *
     * @return {@code true} if the capture was discarded.
     */
    public boolean discard() {
        if (closed) {
            return discarded;
        }
        if (renderDoc.discardFrameCapture(devicePointer, windowHandle)) {
            closed = true;
            discarded = true;
            succeeded = false;
            return true;
        }
        // Discard unsupported (e.g. RenderDoc < 1.4.0): leave the scope open so
        // close() still ends the capture rather than leaving RenderDoc stuck
        // mid-capture.
        return false;
    }

    public boolean isSucceeded() {
        return succeeded;
    }

    public boolean isDiscarded() {
        return discarded;
    }

    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            succeeded = renderDoc.endFrameCapture(devicePointer, windowHandle);
        }
    }
}
