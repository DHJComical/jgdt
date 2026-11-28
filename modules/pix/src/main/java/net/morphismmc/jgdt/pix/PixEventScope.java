package net.morphismmc.jgdt.pix;

/**
 * Try-with-resources scope managing {@link Pix#beginEvent(long, String)} and {@link Pix#endEvent()}.
 */
public final class PixEventScope implements AutoCloseable {

    static final PixEventScope NO_OP = new PixEventScope(null);

    private final Pix pix;
    private boolean closed;

    PixEventScope(Pix pix) {
        this.pix = pix;
    }

    public boolean isActive() {
        return pix != null && pix.isAvailable();
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (pix != null) {
                pix.endEvent();
            }
        }
    }
}
