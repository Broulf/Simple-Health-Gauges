package org.broulf.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.Mob;
import org.broulf.healthguage.MobAbsorptionSync;
import org.broulf.healthguage.client.HealthGaugeConfig;

public final class SimpleHealthGaugesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HealthGaugeConfig.initialize();
        ClientPlayNetworking.registerGlobalReceiver(MobAbsorptionSync.Update.TYPE, (update, context) -> {
            if (Float.isFinite(update.amount()) && update.amount() >= 0.0F
                    && context.player().level().getEntity(update.entityId()) instanceof Mob mob) {
                ((MobAbsorptionSync.ClientState) mob).simpleHealthGauges$setSyncedAbsorption(update.amount());
            }
        });
    }
}
