package org.broulf.healthguage.client.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.broulf.healthguage.client.ImmediateGaugeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void simpleHealthGauges$begin(CallbackInfo callback) {
        ImmediateGaugeRenderer.begin();
    }

    @Inject(method = "renderEntities", at = @At("TAIL"))
    private void simpleHealthGauges$draw(CallbackInfo callback) {
        ImmediateGaugeRenderer.draw();
    }
}
