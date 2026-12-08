package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import org.broulf.healthguage.client.GaugeSample;
import org.broulf.healthguage.client.HealthGaugeConfig;
import org.broulf.healthguage.client.ImmediateGaugeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityDispatcherMixin {
    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FF"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void simpleHealthGauges$collect(Args args) {
        HealthGaugeConfig config = ImmediateGaugeRenderer.frameConfig();
        if (config == null) {
            return;
        }
        Entity entity = args.get(0);
        float partialTick = args.get(2);
        double distanceSquared = ((EntityRenderDispatcher) (Object) this).distanceToSqr(entity);
        GaugeSample sample = GaugeSample.collect(entity, entity.getViewYRot(partialTick), distanceSquared, config);
        if (sample != null) {
            boolean score = entity instanceof Player player && distanceSquared < 100.0
                    && player.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null;
            boolean extraEars = sample.player() && "deadmau5".equals(entity.getDisplayName().getString());
            ImmediateGaugeRenderer.collect(sample, args.get(3), score, extraEars);
        }
    }
}
