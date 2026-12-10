package org.broulf.healthguage.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.broulf.healthguage.MobAbsorptionSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingEntityAbsorptionMixin implements MobAbsorptionSync.ClientState {
    @Shadow
    private float absorptionAmount;

    // A negative value means the client has not received an update for this mob.
    @Unique
    private float simpleHealthGauges$syncedAbsorption = -1.0F;

    @Inject(method = "internalSetAbsorptionAmount", at = @At("HEAD"))
    private void simpleHealthGauges$sendAbsorptionChange(float amount, CallbackInfo callback) {
        if (amount != absorptionAmount && (Object) this instanceof Mob mob) {
            MobAbsorptionSync.sendChange(mob, amount);
        }
    }

    @Override
    public float simpleHealthGauges$getSyncedAbsorption() {
        return simpleHealthGauges$syncedAbsorption;
    }

    @Override
    public void simpleHealthGauges$setSyncedAbsorption(float amount) {
        simpleHealthGauges$syncedAbsorption = amount;
    }
}
