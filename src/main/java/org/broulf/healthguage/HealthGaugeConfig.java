package org.broulf.healthguage;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HealthGaugeConfig {
    public static final ModConfigSpec.IntValue RENDER_DISTANCE;
    public static final ModConfigSpec.IntValue MAX_DISPLAYS;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("rendering");
        RENDER_DISTANCE = builder
                .comment("Maximum distance in blocks from the camera to a health gauge's entity.")
                .defineInRange("renderDistance", 32, 1, Integer.MAX_VALUE);
        MAX_DISPLAYS = builder
                .comment("Maximum health gauges drawn at once. Closer entities have priority.",
                        "Set to 0 to hide all gauges.")
                .defineInRange("maxDisplays", 32, 0, Integer.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private HealthGaugeConfig() {
    }
}
