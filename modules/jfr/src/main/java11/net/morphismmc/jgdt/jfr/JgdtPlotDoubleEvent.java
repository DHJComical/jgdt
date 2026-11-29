package net.morphismmc.jgdt.jfr;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("jgdt.PlotDouble")
@Label("JGDT Plot (Double)")
@Category({"JGDT", "Graphics"})
@StackTrace(false)
class JgdtPlotDoubleEvent extends Event {

    @Label("Name")
    String name;

    @Label("Value")
    double value;
}
