package net.morphismmc.jgdt.jfr;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("jgdt.PlotLong")
@Label("JGDT Plot (Long)")
@Category({"JGDT", "Graphics"})
@StackTrace(false)
class JgdtPlotLongEvent extends Event {

    @Label("Name")
    String name;

    @Label("Value")
    long value;
}
