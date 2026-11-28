package net.morphismmc.jgdt.nvtx;

final class NvtxNatives {

    static final String LIBRARY_NAME = "jgdt_nvtx";
    private static volatile boolean injectionChecked;

    private NvtxNatives() {}

    static boolean ensureLoaded() {
        boolean ok = NativeLoader.load(LIBRARY_NAME);
        if (ok && !injectionChecked) {
            injectionChecked = true;
            String override = System.getProperty(Nvtx.NVTX_PATH_PROPERTY);
            if (override != null && !override.trim().isEmpty()) {
                nativeSetInjectionPath(override.trim());
            }
        }
        return ok;
    }

    static boolean isFfmActive() {
        return false;
    }

    static native void nativeSetInjectionPath(String path);

    static native int nativeRangePush(String message, int argbColor, int category);

    static native int nativeRangePop();

    static native long nativeRangeStart(String message, int argbColor, int category);

    static native void nativeRangeEnd(long rangeId);

    static native void nativeMark(String message, int argbColor, int category);

    static native void nativeNameCategory(int category, String name);

    static native void nativeNameCurrentThread(String name);

    static native long nativeDomainCreate(String name);

    static native void nativeDomainDestroy(long domainHandle);

    static native long nativeDomainRegisterString(long domainHandle, String str);

    static native int nativeDomainRangePush(long domainHandle, String message, int argbColor, int category);

    static native int nativeDomainRangePushRegistered(long domainHandle, long strHandle, int argbColor, int category);

    static native int nativeDomainRangePop(long domainHandle);

    static native long nativeDomainRangeStart(long domainHandle, String message, int argbColor, int category);

    static native void nativeDomainRangeEnd(long domainHandle, long rangeId);

    static native void nativeDomainMark(long domainHandle, String message, int argbColor, int category);

    static native void nativeDomainMarkRegistered(long domainHandle, long strHandle, int argbColor, int category);

    static native void nativeDomainNameCategory(long domainHandle, int category, String name);
}
