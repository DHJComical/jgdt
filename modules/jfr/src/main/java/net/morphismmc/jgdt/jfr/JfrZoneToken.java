package net.morphismmc.jgdt.jfr;

/**
 * Internal handle implemented by Java 11+ JFR zone events so Java 8 base types can close them
 * without referencing {@code jdk.jfr.Event}.
 */
interface JfrZoneToken {

    void endZone();
}
