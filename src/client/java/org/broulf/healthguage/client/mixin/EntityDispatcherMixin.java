package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.broulf.healthguage.client.GaugeRenderState;
import org.broulf.healthguage.client.GaugeSample;
import org.broulf.healthguage.client.HealthGaugeConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityDispatcherMixin {
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void simpleHealthGauges$extract(Entity entity, float partialTick,
                                           CallbackInfoReturnable<EntityRenderState> callback) {
        EntityRenderState state = callback.getReturnValue();
        GaugeSample sample = GaugeSample.collect(entity, entity.getYRot(partialTick), state.distanceToCameraSq,
                HealthGaugeConfig.current());
        ((GaugeRenderState) state).simpleHealthGauges$set(sample);
    }
}
