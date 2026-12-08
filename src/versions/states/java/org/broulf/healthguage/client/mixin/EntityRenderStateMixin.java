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
    @Unique
    private boolean simpleHealthGauges$score;
    @Unique
    private boolean simpleHealthGauges$extraEars;

    @Override
    public GaugeSample simpleHealthGauges$sample() {
        return simpleHealthGauges$sample;
    }

    @Override
    public void simpleHealthGauges$set(GaugeSample sample, boolean score, boolean extraEars) {
        simpleHealthGauges$sample = sample;
        simpleHealthGauges$score = score;
        simpleHealthGauges$extraEars = extraEars;
    }

    @Override
    public boolean simpleHealthGauges$score() {
        return simpleHealthGauges$score;
    }

    @Override
    public boolean simpleHealthGauges$extraEars() {
        return simpleHealthGauges$extraEars;
    }

}
