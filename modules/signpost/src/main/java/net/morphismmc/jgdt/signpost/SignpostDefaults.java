package net.morphismmc.jgdt.signpost;

final class SignpostDefaults {

    private static volatile Signpost defaultInstance;

    private SignpostDefaults() {}

    static Signpost getDefault() {
        Signpost current = defaultInstance;
        if (current != null) {
            return current;
        }
        synchronized (SignpostDefaults.class) {
            if (defaultInstance != null) {
                return defaultInstance;
            }
            if (!SignpostNatives.ensureLoaded() || !SignpostNatives.nativeIsAvailable()) {
                defaultInstance = NoOpSignpost.INSTANCE;
                return defaultInstance;
            }
            String subsystem = System.getProperty(Signpost.SUBSYSTEM_PROPERTY, Signpost.DEFAULT_SUBSYSTEM)
                    .trim();
            if (subsystem.isEmpty()) {
                subsystem = Signpost.DEFAULT_SUBSYSTEM;
            }
            String category = System.getProperty(Signpost.CATEGORY_PROPERTY, Signpost.POINTS_OF_INTEREST_CATEGORY)
                    .trim();
            if (category.isEmpty()) {
                category = Signpost.POINTS_OF_INTEREST_CATEGORY;
            }
            long handle = SignpostNatives.nativeCreateLog(subsystem, category);
            defaultInstance = handle != 0L ? new ActiveSignpost(handle, false) : NoOpSignpost.INSTANCE;
            return defaultInstance;
        }
    }
}
