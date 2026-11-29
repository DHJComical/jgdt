package net.morphismmc.jgdt.jfr;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("jgdt.Zone")
@Label("JGDT Zone")
@Category({"JGDT", "Graphics"})
@StackTrace(false)
class JgdtZoneEvent extends Event implements JfrZoneToken {

    @Label("Name")
    String name;

    @Label("Color (ARGB)")
    int color;

    @Override
    public void endZone() {
        end();
        if (shouldCommit()) {
            commit();
        }
    }
}
