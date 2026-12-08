package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import org.broulf.healthguage.BitHealthGauges;
import org.broulf.healthguage.HealthGaugeConfig;
import org.broulf.healthguage.MobAbsorptionSync;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = BitHealthGauges.MODID, value = Dist.CLIENT)
public final class HealthGaugeRenderer {
    private static final float PIXEL_SIZE = 0.022F;
    private static final float NAME_TAG_SCALE = 0.025F;
    private static final float PLAYER_GAUGE_GAP = 0.125F;
    private static final int HEART_SIZE = 9;
    private static final int BAR_LEFT = HEART_SIZE;
    private static final int BAR_WIDTH = 30;
    private static final int BAR_RIGHT = BAR_LEFT + BAR_WIDTH;
    private static final int GAUGE_WIDTH = BAR_RIGHT + 1;
    private static final int BAR_OUTLINE = 0xFF000000;
    private static final int BAR_TRACK = 0xFF4E4E4E;
    private static final int ABSORPTION_HIGHLIGHT = 0xFFFFD652;
    private static final int ABSORPTION_SHADE = 0xFFE3A922;
    private static final float BAR_DEPTH = -0.125F;

    private static final List<Gauge> PENDING_GAUGES = new ArrayList<>();
    private static final Comparator<Gauge> BY_DISTANCE = Comparator.comparingDouble(Gauge::distanceSquared);
    private static int frameDisplayLimit;
    private static double frameDistanceSquared;

    private HealthGaugeRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            PENDING_GAUGES.clear();
            Minecraft minecraft = Minecraft.getInstance();
            frameDisplayLimit = minecraft.player == null || minecraft.options.hideGui
                    ? 0 : HealthGaugeConfig.MAX_DISPLAYS.get();
            double distance = HealthGaugeConfig.RENDER_DISTANCE.get();
            frameDistanceSquared = distance * distance;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            int count = Math.min(frameDisplayLimit, PENDING_GAUGES.size());
            frameDisplayLimit = 0;
            if (count > 0) {
                if (count < PENDING_GAUGES.size()) {
                    PENDING_GAUGES.sort(BY_DISTANCE);
                }
                drawGauges(count);
            }
            PENDING_GAUGES.clear();
        }
    }

    // NeoForge fires this before checking whether the vanilla name tag should draw.
    @SubscribeEvent
    public static void collectGauge(RenderNameTagEvent event) {
        if (frameDisplayLimit == 0 || !(event.getEntity() instanceof LivingEntity entity)
                || !(entity instanceof Mob || entity instanceof Player)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        double distanceSquared = minecraft.getEntityRenderDispatcher().distanceToSqr(entity);
        if (distanceSquared > frameDistanceSquared || entity.isSpectator() || entity.isInvisibleTo(minecraft.player)) {
            return;
        }
        if (entity instanceof Mob
                && HealthGaugeConfig.isMobBlacklisted(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) {
            return;
        }

        float maxHealth = entity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }
        float health = Mth.clamp(entity.getHealth() / maxHealth, 0.0F, 1.0F);
        float absorption = 0.0F;
        float absorptionAmount = MobAbsorptionSync.displayAmount(entity);
        if (absorptionAmount > 0.0F) {
            float absorptionScale = health >= 1.0F
                    ? Math.max(absorptionAmount, entity.getMaxAbsorption()) : maxHealth;
            absorption = Mth.clamp(absorptionAmount / absorptionScale, 0.0F, 1.0F);
        }

        Vec3 attachment = entity.getAttachments()
                .getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(event.getPartialTick()));
        if (attachment == null) {
            attachment = new Vec3(0.0, entity.getBbHeight(), 0.0);
        }

        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        try {
            poses.translate(attachment.x, attachment.y + 0.5, attachment.z);
            float gaugeY = 12.0F;
            if (entity instanceof Player player) {
                // Match the vanilla name tag's rise when a below-name score is shown.
                if (distanceSquared < 100.0
                        && player.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null) {
                    poses.translate(0.0F, 9.0F * 1.15F * NAME_TAG_SCALE, 0.0F);
                }
                Component name = event.getContent();
                float nameTagTop = name != null && "deadmau5".equals(name.getString()) ? -11.0F : -1.0F;
                gaugeY = nameTagTop * NAME_TAG_SCALE / PIXEL_SIZE - HEART_SIZE - PLAYER_GAUGE_GAP;
            }
            poses.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
            poses.scale(PIXEL_SIZE, -PIXEL_SIZE, PIXEL_SIZE);
            poses.translate(-GAUGE_WIDTH / 2.0F, gaugeY, 0.0F);

            PENDING_GAUGES.add(new Gauge(new Matrix4f(poses.last().pose()), health, absorption, distanceSquared));
        } finally {
            poses.popPose();
        }
    }

    private static void drawGauges(int count) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType barRenderType = RenderType.textBackground();
        VertexConsumer bars = buffers.getBuffer(barRenderType);
        for (int index = 0; index < count; index++) {
            Gauge gauge = PENDING_GAUGES.get(index);
            drawBar(bars, gauge.matrix(), gauge.health(), gauge.absorption());
        }
        buffers.endBatch(barRenderType);

        GuiSpriteManager sprites = minecraft.getGuiSprites();
        TextureAtlasSprite outline = sprites.getSprite(Gui.HeartType.CONTAINER.getSprite(false, false, false));
        RenderType outlineRenderType = RenderType.text(outline.atlasLocation());
        VertexConsumer outlines = buffers.getBuffer(outlineRenderType);
        for (int index = 0; index < count; index++) {
            drawHeartSprite(outlines, PENDING_GAUGES.get(index).matrix(), outline);
        }
        buffers.endBatch(outlineRenderType);

        // Bias the fill toward the camera so shader batching cannot resolve the outline at the same depth.
        RenderType fillRenderType = RenderType.textPolygonOffset(outline.atlasLocation());
        VertexConsumer fills = buffers.getBuffer(fillRenderType);
        for (int index = 0; index < count; index++) {
            Gauge gauge = PENDING_GAUGES.get(index);
            Gui.HeartType heartType = HealthBand.forHealth(gauge.health()).heartType;
            TextureAtlasSprite fill = sprites.getSprite(heartType.getSprite(false, false, false));
            drawHeartSprite(fills, gauge.matrix(), fill);
        }
        buffers.endBatch(fillRenderType);
    }

    private static void drawHeartSprite(VertexConsumer vertices, Matrix4f matrix, TextureAtlasSprite sprite) {
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        vertices.addVertex(matrix, 0, 0, 0).setColor(0xFFFFFFFF).setUv(u0, v0).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, 0, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u0, v1).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u1, v1).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, 0, 0).setColor(0xFFFFFFFF).setUv(u1, v0).setLight(LightTexture.FULL_BRIGHT);
    }

    private static void drawBar(VertexConsumer vertices, Matrix4f matrix, float health, float absorption) {
        // Each row steps left to follow the logo's outline and join the heart.
        rectangle(vertices, matrix, BAR_LEFT - 1, 3, BAR_RIGHT + 1, 4, BAR_OUTLINE);
        rectangle(vertices, matrix, BAR_LEFT - 3, 6, BAR_RIGHT - 1, 7, BAR_OUTLINE);

        int fillWidth = filledPixels(health);
        int absorptionWidth = filledPixels(absorption);
        int[] shades = HealthBand.forHealth(health).barShades;
        drawBarRow(vertices, matrix, BAR_LEFT, 4, fillWidth, shades, absorptionWidth, ABSORPTION_HIGHLIGHT);
        drawBarRow(vertices, matrix, BAR_LEFT - 1, 5, fillWidth, shades, absorptionWidth, ABSORPTION_SHADE);
    }

    private static int filledPixels(float fraction) {
        return fraction > 0.0F ? Math.max(1, Mth.floor(fraction * BAR_WIDTH)) : 0;
    }

    private static void drawBarRow(VertexConsumer vertices, Matrix4f matrix, int start, int y,
                                   int fillWidth, int[] shades, int absorptionWidth, int absorptionColor) {
        int rowEnd = start + BAR_WIDTH;
        int healthEnd = start + fillWidth;
        boolean fullHealth = healthEnd == rowEnd;
        int absorptionStart = fullHealth ? start : healthEnd;
        int absorptionEnd = Math.min(absorptionStart + absorptionWidth, rowEnd);
        // Leave the gold span out of the base fill to avoid drawing overlapping quads.
        int healthStart = fullHealth ? absorptionEnd : start;
        for (int shade = 0; shade < shades.length; shade++) {
            int left = Math.max(healthStart, start + shade * BAR_WIDTH / shades.length);
            int right = Math.min(healthEnd, start + (shade + 1) * BAR_WIDTH / shades.length);
            if (left < right) {
                rectangle(vertices, matrix, left, y, right, y + 1, shades[shade]);
            }
        }
        int trackStart = Math.max(healthEnd, absorptionEnd);
        if (trackStart < rowEnd) {
            rectangle(vertices, matrix, trackStart, y, rowEnd, y + 1, BAR_TRACK);
        }
        if (absorptionStart < absorptionEnd) {
            rectangle(vertices, matrix, absorptionStart, y, absorptionEnd, y + 1, absorptionColor);
        }
        rectangle(vertices, matrix, rowEnd, y, rowEnd + 1, y + 1, BAR_OUTLINE);
    }

    private static void rectangle(VertexConsumer vertices, Matrix4f matrix, int left, int top,
                                  int right, int bottom, int color) {
        vertices.addVertex(matrix, left, top, BAR_DEPTH).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, left, bottom, BAR_DEPTH).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, right, bottom, BAR_DEPTH).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, right, top, BAR_DEPTH).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }

    private record Gauge(Matrix4f matrix, float health, float absorption, double distanceSquared) {
    }

    private enum HealthBand {
        RED(Gui.HeartType.NORMAL, 0xFF881414, 0xFF9E1A19, 0xFFD32B2B),
        GREEN(Gui.HeartType.POISIONED, 0xFF53510B, 0xFF69660E, 0xFF8B8712),
        BLACK(Gui.HeartType.WITHERED, 0xFF141414, 0xFF1D1D1D, 0xFF2B2B2B);

        private final Gui.HeartType heartType;
        private final int[] barShades;

        HealthBand(Gui.HeartType heartType, int... barShades) {
            this.heartType = heartType;
            this.barShades = barShades;
        }

        private static HealthBand forHealth(float health) {
            if (health >= 0.66F) {
                return RED;
            }
            if (health >= 0.33F) {
                return GREEN;
            }
            return BLACK;
        }
    }
}
