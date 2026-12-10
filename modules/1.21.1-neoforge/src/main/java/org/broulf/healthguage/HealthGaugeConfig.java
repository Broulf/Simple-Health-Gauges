package org.broulf.healthguage;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class HealthGaugeConfig {
    public static final ModConfigSpec.IntValue RENDER_DISTANCE;
    public static final ModConfigSpec.IntValue MAX_DISPLAYS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLISTED_MOBS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLISTED_MODS;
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

        builder.push("blacklist");
        BLACKLISTED_MOBS = builder
                .comment("Hide gauges for these mob IDs, including IDs from mods. Use the namespace:mob format.")
                .defineListAllowEmpty("mobs", List.of("minecraft:ender_dragon"), () -> "minecraft:zombie",
                        value -> value instanceof String id && id.indexOf(':') > 0 && !id.endsWith(":")
                                && ResourceLocation.tryParse(id) != null);
        BLACKLISTED_MODS = builder
                .comment("Hide gauges for all mobs from these namespaces, such as examplemod or minecraft.")
                .defineListAllowEmpty("mods", List.of(), () -> "examplemod",
                        value -> value instanceof String id && !id.isEmpty() && ResourceLocation.isValidNamespace(id));
        builder.pop();
        SPEC = builder.build();
    }

    private HealthGaugeConfig() {
    }

    public static boolean isMobBlacklisted(ResourceLocation mobId) {
        return BLACKLISTED_MOBS.get().contains(mobId.toString())
                || BLACKLISTED_MODS.get().contains(mobId.getNamespace());
    }
}
