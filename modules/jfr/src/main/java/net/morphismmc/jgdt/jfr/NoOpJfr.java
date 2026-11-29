package net.morphismmc.jgdt.jfr;

final class NoOpJfr implements Jfr {

    static final NoOpJfr INSTANCE = new NoOpJfr();

    private NoOpJfr() {}

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean isRecording() {
        return false;
    }

    @Override
    public JfrZoneScope zone(String name, int argbColor) {
        return JfrZoneScope.NO_OP;
    }

    @Override
    public void mark(String name, int argbColor) {}

    @Override
    public void frameMark() {}

    @Override
    public void plot(String name, double value) {}

    @Override
    public void plot(String name, long value) {}
}
