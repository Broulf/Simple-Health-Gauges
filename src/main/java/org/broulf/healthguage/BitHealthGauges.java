package org.broulf.healthguage;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(BitHealthGauges.MODID)
public class BitHealthGauges {
    public static final String MODID = "bit_health_gauges";

    public BitHealthGauges(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, HealthGaugeConfig.SPEC);
    }
}
