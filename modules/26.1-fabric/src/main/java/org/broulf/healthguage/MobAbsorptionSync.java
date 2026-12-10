package org.broulf.healthguage;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class MobAbsorptionSync {
    private MobAbsorptionSync() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Update.TYPE, Update.CODEC);
    }

    public static void startTracking(Entity entity, ServerPlayer player) {
        if (entity instanceof Mob mob && mob.getAbsorptionAmount() > 0.0F) {
            send(player, new Update(mob.getId(), mob.getAbsorptionAmount()));
        }
    }

    public static void sendChange(Mob mob, float amount) {
        // Absorption restored off-thread is sent when the player starts tracking the mob.
        if (mob.level() instanceof ServerLevel level && level.getServer().isSameThread()) {
            Update update = new Update(mob.getId(), amount);
            for (ServerPlayer player : PlayerLookup.tracking(mob)) {
                send(player, update);
            }
        }
    }

    private static void send(ServerPlayer player, Update update) {
        if (ServerPlayNetworking.canSend(player, Update.TYPE)) {
            ServerPlayNetworking.send(player, update);
        }
    }

    public static float displayAmount(LivingEntity entity) {
        if (entity instanceof Mob mob) {
            float synced = ((ClientState) mob).simpleHealthGauges$getSyncedAbsorption();
            if (synced >= 0.0F) {
                return synced;
            }
        }
        return entity.getAbsorptionAmount();
    }

    public interface ClientState {
        float simpleHealthGauges$getSyncedAbsorption();

        void simpleHealthGauges$setSyncedAbsorption(float amount);
    }

    public record Update(int entityId, float amount) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(GameIdentifiers.mod("mob_absorption"));
        private static final StreamCodec<ByteBuf, Update> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Update::entityId,
                ByteBufCodecs.FLOAT, Update::amount,
                Update::new);

        @Override
        public Type<Update> type() {
            return TYPE;
        }
    }
}
