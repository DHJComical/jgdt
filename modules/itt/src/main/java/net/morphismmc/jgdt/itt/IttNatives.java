package net.morphismmc.jgdt.itt;

final class IttNatives {

    static final String LIBRARY_NAME = "jgdt_itt";
    private static volatile boolean collectorPathChecked;

    private IttNatives() {}

    static boolean ensureLoaded() {
        boolean ok = NativeLoader.load(LIBRARY_NAME);
        if (ok && !collectorPathChecked) {
            collectorPathChecked = true;
            String override = System.getProperty(Itt.ITT_PATH_PROPERTY);
            if (override != null && !override.trim().isEmpty()) {
                nativeSetCollectorPath(override.trim());
            }
        }
        return ok;
    }

    static boolean isFfmActive() {
        return false;
    }

    static native void nativeSetCollectorPath(String path);

    static native long nativeDomainCreate(String name);

    static native void nativeDomainSetEnabled(long domainHandle, boolean enabled);

    static native boolean nativeDomainIsEnabled(long domainHandle);

    static native long nativeStringHandleCreate(String value);

    static native void nativeTaskBegin(long domainHandle, long stringHandle);

    static native void nativeTaskEnd(long domainHandle);

    static native void nativeFrameBegin(long domainHandle);

    static native void nativeFrameEnd(long domainHandle);

    static native void nativeMarker(long domainHandle, long stringHandle, int scope);

    static native long nativeCounterCreate(String name, String domainName, int metadataType);

    static native void nativeCounterSetLong(long counterHandle, long value);

    static native void nativeCounterSetDouble(long counterHandle, double value);

    static native void nativeCounterIncDelta(long counterHandle, long delta);

    static native void nativeCounterDecDelta(long counterHandle, long delta);

    static native void nativeCounterDestroy(long counterHandle);

    static native void nativeThreadSetName(String name);

    static native void nativePause();

    static native void nativeResume();

    static native void nativeDetach();
}
