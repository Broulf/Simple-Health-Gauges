package org.broulf.healthguage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.broulf.healthguage.MobAbsorptionSync;

public record GaugeSample(Vec3 attachment, boolean player, float health, float absorption, double distanceSquared) {
    public static GaugeSample collect(Entity candidate, float yaw, double distanceSquared, HealthGaugeConfig config) {
        if (!(candidate instanceof LivingEntity entity) || !(entity instanceof Mob || entity instanceof Player)) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        double distance = config.renderDistance();
        if (minecraft.player == null || entity.level() != minecraft.level || minecraft.options.hideGui
                || config.maxDisplays() == 0 || distanceSquared > distance * distance
                || entity.isSpectator() || entity.isInvisibleTo(minecraft.player)) {
            return null;
        }
        if (entity instanceof Mob
                && config.isMobBlacklisted(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) {
            return null;
        }
        float maxHealth = entity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return null;
        }
        float health = Mth.clamp(entity.getHealth() / maxHealth, 0.0F, 1.0F);
        float absorption = 0.0F;
        float absorptionAmount = MobAbsorptionSync.displayAmount(entity);
        if (absorptionAmount > 0.0F) {
            float absorptionScale = health >= 1.0F
                    ? Math.max(absorptionAmount, entity.getMaxAbsorption()) : maxHealth;
            absorption = Mth.clamp(absorptionAmount / absorptionScale, 0.0F, 1.0F);
        }
        Vec3 attachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, yaw);
        if (attachment == null) {
            attachment = new Vec3(0.0, entity.getBbHeight(), 0.0);
        }
        return new GaugeSample(attachment, entity instanceof Player, health, absorption, distanceSquared);
    }
}
