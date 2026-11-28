package de.staticfx.heavysuspension;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HeavySuspensionConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Logs the suspension values of every wheel each physics step")
            .define("debugLogging", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private HeavySuspensionConfig() {
    }

    public static boolean debugLogging() {
        return SPEC.isLoaded() && DEBUG_LOGGING.get();
    }
}
