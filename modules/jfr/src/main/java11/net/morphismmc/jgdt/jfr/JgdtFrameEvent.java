package net.morphismmc.jgdt.jfr;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("jgdt.Frame")
@Label("JGDT Frame")
@Category({"JGDT", "Graphics"})
@StackTrace(false)
class JgdtFrameEvent extends Event {

    @Label("Frame Index")
    long frameIndex;
}
