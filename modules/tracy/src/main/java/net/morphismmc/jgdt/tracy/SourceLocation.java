package net.morphismmc.jgdt.tracy;

/**
 * Cached native source location metadata for zero-allocation Tracy zone emission.
 */
public final class SourceLocation {

    private final String name;
    private final String function;
    private final String file;
    private final int line;
    private final int color;
    private final long pointer;

    SourceLocation(String name, String function, String file, int line, int color, long pointer) {
        this.name = name;
        this.function = function;
        this.file = file;
        this.line = line;
        this.color = color;
        this.pointer = pointer;
    }

    public String getName() {
        return name;
    }

    public String getFunction() {
        return function;
    }

    public String getFile() {
        return file;
    }

    public int getLine() {
        return line;
    }

    public int getColor() {
        return color;
    }

    public boolean isValid() {
        return pointer != 0L;
    }

    long nativePointer() {
        return pointer;
    }
}
