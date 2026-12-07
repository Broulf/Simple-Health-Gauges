package org.broulf.healthguage;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(8bitHealthGauges.MODID)
public class 8bitHealthGauges {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "bit_health_gauges";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public 8bitHealthGauges(IEventBus modEventBus, ModContainer modContainer) {
    }
}
