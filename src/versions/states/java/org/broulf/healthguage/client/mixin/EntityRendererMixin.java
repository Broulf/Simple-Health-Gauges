package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import org.broulf.healthguage.client.GaugeRenderState;
import org.broulf.healthguage.client.GaugeSample;
import org.broulf.healthguage.client.HealthGaugeConfig;
import org.broulf.healthguage.client.ImmediateGaugeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void simpleHealthGauges$extract(Entity entity, EntityRenderState state, float partialTick,
                                           CallbackInfo callback) {
        HealthGaugeConfig config = ImmediateGaugeRenderer.frameConfig();
        GaugeSample sample = config == null ? null
                : GaugeSample.collect(entity, entity.getViewYRot(partialTick), state.distanceToCameraSq, config);
        boolean score = sample != null && entity instanceof Player player && state.distanceToCameraSq < 100.0
                && player.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null;
        boolean extraEars = sample != null && sample.player() && "deadmau5".equals(entity.getDisplayName().getString());
        ((GaugeRenderState) state).simpleHealthGauges$set(sample, score, extraEars);
    }
}
