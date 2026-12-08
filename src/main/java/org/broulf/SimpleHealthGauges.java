package org.broulf;

import net.fabricmc.api.ModInitializer;
import org.broulf.healthguage.MobAbsorptionSync;

public final class SimpleHealthGauges implements ModInitializer {
    @Override
    public void onInitialize() {
        MobAbsorptionSync.register();
    }
}
