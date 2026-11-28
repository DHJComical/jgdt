package net.morphismmc.jgdt.tracy;

import java.nio.ByteBuffer;

final class TracyNatives {

    static final String LIBRARY_NAME = "jgdt_tracy";

    static final ThreadLocal<long[]> ZONE_CTX_SCRATCH = new ThreadLocal<long[]>() {
        @Override
        protected long[] initialValue() {
            return new long[2];
        }
    };

    private TracyNatives() {}

    static boolean ensureLoaded() {
        return NativeLoader.load(LIBRARY_NAME);
    }

    static boolean isFfmActive() {
        return false;
    }

    static native boolean nativeIsConnected();

    static native long nativeGetTime();

    static native long nativeInternString(String value);

    static native long nativeAllocSourceLocation(String name, String function, String file, int line, int color);

    static native long nativeZoneBeginRaw(long srcLocPtr);

    static native void nativeZoneEndRaw(long token);

    static native void nativeZoneBegin(long srcLocPtr, boolean active, long[] outCtx2);

    static native void nativeZoneEnd(int id, boolean active, long connectionId);

    static native void nativeZoneText(int id, boolean active, long connectionId, String text);

    static native void nativeZoneName(int id, boolean active, long connectionId, String name);

    static native void nativeZoneColor(int id, boolean active, long connectionId, int color);

    static native void nativeZoneValue(int id, boolean active, long connectionId, long value);

    static native void nativeFrameMark(String name);

    static native void nativeFrameMarkPtr(long namePtr);

    static native void nativeFrameMarkStart(String name);

    static native void nativeFrameMarkStartPtr(long namePtr);

    static native void nativeFrameMarkEnd(String name);

    static native void nativeFrameMarkEndPtr(long namePtr);

    static native void nativeFrameImagePtr(long ptr, int width, int height, int offset, boolean flip);

    static native void nativeFrameImageBuffer(ByteBuffer directBuf, int width, int height, int offset, boolean flip);

    static native void nativeFrameImageBytes(byte[] rgbaBytes, int width, int height, int offset, boolean flip);

    static native void nativePlotDouble(String name, double value);

    static native void nativePlotDoublePtr(long namePtr, double value);

    static native void nativePlotFloat(String name, float value);

    static native void nativePlotFloatPtr(long namePtr, float value);

    static native void nativePlotLong(String name, long value);

    static native void nativePlotLongPtr(long namePtr, long value);

    static native void nativePlotConfig(String name, int format, boolean step, boolean fill, int color);

    static native void nativePlotConfigPtr(long namePtr, int format, boolean step, boolean fill, int color);

    static native void nativeMessage(String text, int color);

    static native void nativeMessageSeverity(int severity, String text, int color);

    static native void nativeAppInfo(String text);

    static native void nativeSetThreadName(String name);

    static native void nativeFiberEnter(String name);

    static native void nativeFiberLeave();

    static native void nativeMemoryAlloc(long ptr, long size);

    static native void nativeMemoryFree(long ptr);

    static native void nativeMemoryAllocNamed(long ptr, long size, String name);

    static native void nativeMemoryAllocNamedPtr(long ptr, long size, long namePtr);

    static native void nativeMemoryFreeNamed(long ptr, String name);

    static native void nativeMemoryFreeNamedPtr(long ptr, long namePtr);

    static native void nativeMemoryDiscard(String name);

    static native void nativeMemoryDiscardPtr(long namePtr);

    static native long nativeLockAnnounce(long srcLocPtr);

    static native void nativeLockTerminate(long lockPtr);

    static native boolean nativeLockBeforeLock(long lockPtr);

    static native void nativeLockAfterLock(long lockPtr);

    static native void nativeLockBeforeUnlock(long lockPtr);

    static native void nativeLockAfterTryLock(long lockPtr, boolean acquired);

    static native void nativeLockCustomName(long lockPtr, String name);

    static native long nativeSharedLockAnnounce(long srcLocPtr);

    static native void nativeSharedLockTerminate(long lockPtr);

    static native boolean nativeSharedLockBeforeLock(long lockPtr);

    static native void nativeSharedLockAfterLock(long lockPtr);

    static native void nativeSharedLockBeforeUnlock(long lockPtr);

    static native void nativeSharedLockAfterTryLock(long lockPtr, boolean acquired);

    static native boolean nativeSharedLockBeforeSharedLock(long lockPtr);

    static native void nativeSharedLockAfterSharedLock(long lockPtr);

    static native void nativeSharedLockBeforeSharedUnlock(long lockPtr);

    static native void nativeSharedLockAfterTrySharedLock(long lockPtr, boolean acquired);

    static native void nativeSharedLockCustomName(long lockPtr, String name);

    static native void nativeGpuNewContext(long gpuTime, float period, byte contextId, byte flags, byte type);

    static native void nativeGpuContextName(byte contextId, String name);

    static native void nativeGpuZoneBegin(long srcLocPtr, short queryId, byte contextId);

    static native void nativeGpuZoneEnd(short queryId, byte contextId);

    static native void nativeGpuTime(long gpuTime, short queryId, byte contextId);

    static native void nativeGpuCalibration(long gpuTime, long cpuDelta, byte contextId);

    static native void nativeGpuTimeSync(long gpuTime, byte contextId);
}
