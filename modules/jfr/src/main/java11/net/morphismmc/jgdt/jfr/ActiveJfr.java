package net.morphismmc.jgdt.jfr;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import jdk.jfr.EventType;
import jdk.jfr.FlightRecorder;
import jdk.jfr.Recording;
import jdk.jfr.RecordingState;

final class ActiveJfr implements Jfr {

    static final ActiveJfr INSTANCE = new ActiveJfr();

    private static final EventType ZONE_TYPE;
    private static final EventType MARK_TYPE;
    private static final EventType FRAME_TYPE;
    private static final EventType PLOT_DOUBLE_TYPE;
    private static final EventType PLOT_LONG_TYPE;

    static {
        FlightRecorder.register(JgdtZoneEvent.class);
        FlightRecorder.register(JgdtMarkEvent.class);
        FlightRecorder.register(JgdtFrameEvent.class);
        FlightRecorder.register(JgdtPlotDoubleEvent.class);
        FlightRecorder.register(JgdtPlotLongEvent.class);

        ZONE_TYPE = EventType.getEventType(JgdtZoneEvent.class);
        MARK_TYPE = EventType.getEventType(JgdtMarkEvent.class);
        FRAME_TYPE = EventType.getEventType(JgdtFrameEvent.class);
        PLOT_DOUBLE_TYPE = EventType.getEventType(JgdtPlotDoubleEvent.class);
        PLOT_LONG_TYPE = EventType.getEventType(JgdtPlotLongEvent.class);
    }

    private final AtomicLong frameCounter = new AtomicLong(0L);

    private ActiveJfr() {}

    @Override
    public boolean isAvailable() {
        return FlightRecorder.isAvailable();
    }

    @Override
    public boolean isRecording() {
        if (!FlightRecorder.isAvailable()) {
            return false;
        }
        List<Recording> recordings = FlightRecorder.getFlightRecorder().getRecordings();
        for (int i = 0; i < recordings.size(); i++) {
            if (recordings.get(i).getState() == RecordingState.RUNNING) {
                return true;
            }
        }
        return false;
    }

    @Override
    public JfrZoneScope zone(String name, int argbColor) {
        if (name == null || !ZONE_TYPE.isEnabled()) {
            return JfrZoneScope.NO_OP;
        }
        JgdtZoneEvent event = new JgdtZoneEvent();
        event.name = name;
        event.color = argbColor;
        event.begin();
        return new JfrZoneScope(event);
    }

    @Override
    public void mark(String name, int argbColor) {
        if (name == null || !MARK_TYPE.isEnabled()) {
            return;
        }
        JgdtMarkEvent event = new JgdtMarkEvent();
        event.name = name;
        event.color = argbColor;
        event.commit();
    }

    @Override
    public void frameMark() {
        long index = frameCounter.incrementAndGet();
        if (!FRAME_TYPE.isEnabled()) {
            return;
        }
        JgdtFrameEvent event = new JgdtFrameEvent();
        event.frameIndex = index;
        event.commit();
    }

    @Override
    public void plot(String name, double value) {
        if (name == null || !PLOT_DOUBLE_TYPE.isEnabled()) {
            return;
        }
        JgdtPlotDoubleEvent event = new JgdtPlotDoubleEvent();
        event.name = name;
        event.value = value;
        event.commit();
    }

    @Override
    public void plot(String name, long value) {
        if (name == null || !PLOT_LONG_TYPE.isEnabled()) {
            return;
        }
        JgdtPlotLongEvent event = new JgdtPlotLongEvent();
        event.name = name;
        event.value = value;
        event.commit();
    }
}
