package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.broulf.healthguage.client.GaugeRenderState;
import org.broulf.healthguage.client.GaugeSample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements GaugeRenderState {
    @Unique
    private GaugeSample simpleHealthGauges$sample;

    @Override
    public GaugeSample simpleHealthGauges$sample() {
        return simpleHealthGauges$sample;
    }

    @Override
    public void simpleHealthGauges$set(GaugeSample sample) {
        simpleHealthGauges$sample = sample;
    }

}
