package org.broulf.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import org.broulf.healthguage.client.ImmediateGaugeRenderer;

public final class GaugeRenderHooks implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WorldRenderEvents.START.register(context -> ImmediateGaugeRenderer.begin());
        WorldRenderEvents.AFTER_ENTITIES.register(context -> ImmediateGaugeRenderer.draw());
    }
}
