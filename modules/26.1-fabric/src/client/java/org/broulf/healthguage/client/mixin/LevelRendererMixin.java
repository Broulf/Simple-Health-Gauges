package org.broulf.healthguage.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.broulf.healthguage.client.SubmittedGaugeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void simpleHealthGauges$submit(PoseStack poses, LevelRenderState level, SubmitNodeCollector submitter,
                                          CallbackInfo callback) {
        SubmittedGaugeRenderer.submit(poses, level, submitter);
    }
}
