package org.broulf.healthguage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = BitHealthGauges.MODID)
public final class MobAbsorptionSync {
    private MobAbsorptionSync() {
    }

    @SubscribeEvent
    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Update.TYPE, Update.CODEC, MobAbsorptionSync::receive);
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof Mob mob) {
            float amount = mob.getAbsorptionAmount();
            if (amount > 0.0F) {
                send(player, new Update(mob.getId(), amount));
            }
        }
    }

    public static void sendChange(Mob mob, float amount) {
        // Mobs loaded from disk off-thread are synchronized when a player starts tracking them.
        if (mob.level() instanceof ServerLevel level && level.getServer().isSameThread()) {
            Update update = new Update(mob.getId(), amount);
            for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayersWatching(mob)) {
                send(player, update);
            }
        }
    }

    private static void send(ServerPlayer player, Update update) {
        if (player.connection.hasChannel(Update.TYPE)) {
            PacketDistributor.sendToPlayer(player, update);
        }
    }

    private static void receive(Update update, IPayloadContext context) {
        Level level = context.player().level();
        if (Float.isFinite(update.amount()) && update.amount() >= 0.0F
                && level.isClientSide() && level.getEntity(update.entityId()) instanceof Mob mob) {
            ((ClientState) mob).simpleHealthGauges$setSyncedAbsorption(update.amount());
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

    private record Update(int entityId, float amount) implements CustomPacketPayload {
        private static final Type<Update> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(BitHealthGauges.MODID, "mob_absorption"));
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
