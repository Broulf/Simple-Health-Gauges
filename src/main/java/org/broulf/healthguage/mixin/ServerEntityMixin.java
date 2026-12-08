package org.broulf.healthguage.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.broulf.healthguage.MobAbsorptionSync;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
abstract class ServerEntityMixin {
    @Shadow
    @Final
    private Entity entity;

    // The spawn bundle must be sent before the client can apply an absorption update.
    @Inject(method = "addPairing", at = @At("TAIL"))
    private void simpleHealthGauges$sendInitialAbsorption(ServerPlayer player, CallbackInfo callback) {
        MobAbsorptionSync.startTracking(entity, player);
    }
}
