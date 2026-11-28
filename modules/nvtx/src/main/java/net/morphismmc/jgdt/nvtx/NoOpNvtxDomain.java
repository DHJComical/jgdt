package net.morphismmc.jgdt.nvtx;

final class NoOpNvtxDomain implements NvtxDomain {

    private static final NvtxStringHandle EMPTY_HANDLE = new NvtxStringHandle(0L);
    private final String name;

    NoOpNvtxDomain(String name) {
        this.name = name != null ? name : "";
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int pushRange(String message) {
        return -1;
    }

    @Override
    public int pushRange(String message, int argbColor) {
        return -1;
    }

    @Override
    public int pushRange(String message, int argbColor, int category) {
        return -1;
    }

    @Override
    public int pushRange(NvtxStringHandle messageHandle, int argbColor, int category) {
        return -1;
    }

    @Override
    public int popRange() {
        return -1;
    }

    @Override
    public NvtxRange range(String message, int argbColor, int category) {
        return NvtxRange.NO_OP;
    }

    @Override
    public NvtxRange range(NvtxStringHandle messageHandle, int argbColor, int category) {
        return NvtxRange.NO_OP;
    }

    @Override
    public long startRange(String message) {
        return 0L;
    }

    @Override
    public long startRange(String message, int argbColor, int category) {
        return 0L;
    }

    @Override
    public void endRange(long rangeId) {}

    @Override
    public void mark(String message, int argbColor, int category) {}

    @Override
    public void mark(NvtxStringHandle messageHandle, int argbColor, int category) {}

    @Override
    public NvtxStringHandle registerString(String value) {
        return EMPTY_HANDLE;
    }

    @Override
    public void nameCategory(int category, String name) {}

    @Override
    public void close() {}
}
