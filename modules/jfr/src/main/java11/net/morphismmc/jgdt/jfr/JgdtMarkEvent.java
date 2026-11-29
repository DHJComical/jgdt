package net.morphismmc.jgdt.jfr;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("jgdt.Mark")
@Label("JGDT Mark")
@Category({"JGDT", "Graphics"})
@StackTrace(false)
class JgdtMarkEvent extends Event {

    @Label("Name")
    String name;

    @Label("Color (ARGB)")
    int color;
}
