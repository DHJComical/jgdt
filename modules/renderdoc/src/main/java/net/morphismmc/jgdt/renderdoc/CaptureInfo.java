package net.morphismmc.jgdt.renderdoc;

import java.util.Objects;

/**
 * Metadata describing a capture produced by RenderDoc.
 */
public final class CaptureInfo {

    private final String path;
    private final long timestampSeconds;

    public CaptureInfo(String path, long timestampSeconds) {
        this.path = Objects.requireNonNull(path, "path");
        this.timestampSeconds = timestampSeconds;
    }

    /**
     * Returns the absolute path to the capture file (.rdc).
     */
    public String getPath() {
        return path;
    }

    /**
     * Returns the capture creation time in seconds since the Unix epoch.
     */
    public long getTimestampSeconds() {
        return timestampSeconds;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CaptureInfo)) {
            return false;
        }
        CaptureInfo other = (CaptureInfo) obj;
        return timestampSeconds == other.timestampSeconds && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        int result = path.hashCode();
        result = 31 * result + Long.hashCode(timestampSeconds);
        return result;
    }

    @Override
    public String toString() {
        return "CaptureInfo{path='" + path + "', timestampSeconds=" + timestampSeconds + "}";
    }
}
