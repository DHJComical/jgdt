package net.morphismmc.jgdt.renderdoc;

/**
 * Semantic version of the negotiated RenderDoc in-application API.
 */
public final class ApiVersion implements Comparable<ApiVersion> {

    public static final ApiVersion NONE = new ApiVersion(0, 0, 0);

    private final int major;
    private final int minor;
    private final int patch;

    public ApiVersion(int major, int minor, int patch) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public int getPatch() {
        return patch;
    }

    public boolean isAtLeast(int reqMajor, int reqMinor, int reqPatch) {
        if (this.major != reqMajor) {
            return this.major > reqMajor;
        }
        if (this.minor != reqMinor) {
            return this.minor > reqMinor;
        }
        return this.patch >= reqPatch;
    }

    @Override
    public int compareTo(ApiVersion other) {
        if (this.major != other.major) {
            return Integer.compare(this.major, other.major);
        }
        if (this.minor != other.minor) {
            return Integer.compare(this.minor, other.minor);
        }
        return Integer.compare(this.patch, other.patch);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ApiVersion)) {
            return false;
        }
        ApiVersion other = (ApiVersion) obj;
        return major == other.major && minor == other.minor && patch == other.patch;
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(major);
        result = 31 * result + Integer.hashCode(minor);
        result = 31 * result + Integer.hashCode(patch);
        return result;
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
