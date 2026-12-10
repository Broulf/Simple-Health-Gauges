package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.broulf.healthguage.client.GaugeRenderState;
import org.broulf.healthguage.client.GaugeSample;
import org.broulf.healthguage.client.ImmediateGaugeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityDispatcherMixin {
    @ModifyArgs(method = DispatcherRenderMethod.DESCRIPTOR, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/EntityRenderer;render("
                    + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void simpleHealthGauges$collect(Args args) {
        GaugeRenderState state = (GaugeRenderState) args.<EntityRenderState>get(0);
        GaugeSample sample = state.simpleHealthGauges$sample();
        if (sample != null && ImmediateGaugeRenderer.frameConfig() != null) {
            ImmediateGaugeRenderer.collect(sample, args.get(1), state.simpleHealthGauges$score(),
                    state.simpleHealthGauges$extraEars());
        }
    }
}
