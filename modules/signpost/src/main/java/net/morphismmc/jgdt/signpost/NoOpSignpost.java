package net.morphismmc.jgdt.signpost;

final class NoOpSignpost implements Signpost {

    static final NoOpSignpost INSTANCE = new NoOpSignpost();

    private NoOpSignpost() {}

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public long generateId() {
        return INVALID_ID;
    }

    @Override
    public long makeId(long pointer) {
        return INVALID_ID;
    }

    @Override
    public void beginInterval(long id, String message) {}

    @Override
    public void endInterval(long id, String message) {}

    @Override
    public SignpostIntervalScope interval(String message) {
        return SignpostIntervalScope.NO_OP;
    }

    @Override
    public void emitEvent(long id, String message) {}

    @Override
    public void frameMark() {}

    @Override
    public void plot(String name, double value) {}

    @Override
    public void plot(String name, long value) {}

    @Override
    public void close() {}
}
