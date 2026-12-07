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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import org.broulf.healthguage.BitHealthGauges;
import org.broulf.healthguage.HealthGaugeConfig;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = BitHealthGauges.MODID, value = Dist.CLIENT)
public final class HealthGaugeRenderer {
    private static final float PIXEL_SIZE = 0.022F;
    private static final int HEART_SIZE = 9;
    private static final int BAR_LEFT = HEART_SIZE;
    private static final int BAR_WIDTH = 40;
    private static final int BAR_RIGHT = BAR_LEFT + BAR_WIDTH;
    private static final int GAUGE_WIDTH = BAR_RIGHT + 1;
    private static final int BAR_OUTLINE = 0xFF000000;
    private static final int BAR_TRACK = 0xFFFFFFFF;
    private static final float BAR_DEPTH = -0.125F;
    private static final int BACKGROUND_COLOR = 0x40000000;
    private static final int BACKGROUND_INSET_X = 2;
    private static final int BACKGROUND_INSET_Y = 1;
    private static final float BACKGROUND_DEPTH = -0.25F;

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

        float maxHealth = entity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }
        float health = Mth.clamp(entity.getHealth() / maxHealth, 0.0F, 1.0F);

        Vec3 attachment = entity.getAttachments()
                .getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(event.getPartialTick()));
        if (attachment == null) {
            attachment = new Vec3(0.0, entity.getBbHeight(), 0.0);
        }

        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        try {
            poses.translate(attachment.x, attachment.y + 0.5, attachment.z);
            poses.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
            poses.scale(PIXEL_SIZE, -PIXEL_SIZE, PIXEL_SIZE);
            // Use the vanilla label's billboard origin to keep a gap below its text.
            poses.translate(-GAUGE_WIDTH / 2.0F, 12.0F, 0.0F);

            PENDING_GAUGES.add(new Gauge(new Matrix4f(poses.last().pose()), health, distanceSquared));
        } finally {
            poses.popPose();
        }
    }

    private static void drawGauges(int count) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType rectangleRenderType = RenderType.textBackground();
        VertexConsumer backgrounds = buffers.getBuffer(rectangleRenderType);
        for (int index = 0; index < count; index++) {
            drawBackground(backgrounds, PENDING_GAUGES.get(index).matrix());
        }
        buffers.endBatch(rectangleRenderType);

        VertexConsumer bars = buffers.getBuffer(rectangleRenderType);
        for (int index = 0; index < count; index++) {
            Gauge gauge = PENDING_GAUGES.get(index);
            drawBar(bars, gauge.matrix(), gauge.health());
        }
        buffers.endBatch(rectangleRenderType);

        GuiSpriteManager sprites = minecraft.getGuiSprites();
        TextureAtlasSprite outline = sprites.getSprite(Gui.HeartType.CONTAINER.getSprite(false, false, false));
        RenderType heartRenderType = RenderType.text(outline.atlasLocation());

        VertexConsumer hearts = buffers.getBuffer(heartRenderType);
        for (int index = 0; index < count; index++) {
            Gauge gauge = PENDING_GAUGES.get(index);
            Gui.HeartType heartType = HealthBand.forHealth(gauge.health()).heartType;
            TextureAtlasSprite fill = sprites.getSprite(heartType.getSprite(false, false, false));
            drawHeartSprite(hearts, gauge.matrix(), outline);
            drawHeartSprite(hearts, gauge.matrix(), fill);
        }
        buffers.endBatch(heartRenderType);
    }

    private static void drawBackground(VertexConsumer vertices, Matrix4f matrix) {
        rectangle(vertices, matrix, -BACKGROUND_INSET_X, -BACKGROUND_INSET_Y,
                GAUGE_WIDTH + BACKGROUND_INSET_X, HEART_SIZE + BACKGROUND_INSET_Y,
                BACKGROUND_DEPTH, BACKGROUND_COLOR);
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

    private static void drawBar(VertexConsumer vertices, Matrix4f matrix, float health) {
        // The left end extends beneath the heart's outline.
        rectangle(vertices, matrix, BAR_LEFT - 1, 2, BAR_RIGHT, 3, BAR_DEPTH, BAR_OUTLINE);
        rectangle(vertices, matrix, BAR_LEFT - 2, 5, BAR_RIGHT, 6, BAR_DEPTH, BAR_OUTLINE);
        rectangle(vertices, matrix, BAR_RIGHT, 3, BAR_RIGHT + 1, 5, BAR_DEPTH, BAR_OUTLINE);

        int fillWidth = health > 0.0F ? Math.max(1, Mth.floor(health * BAR_WIDTH)) : 0;
        int lowerFillWidth = fillWidth > 1 && fillWidth < BAR_WIDTH ? fillWidth - 1 : fillWidth;
        int fillColor = HealthBand.forHealth(health).fillColor;
        drawBarRow(vertices, matrix, 3, fillWidth, fillColor);
        drawBarRow(vertices, matrix, 4, lowerFillWidth, fillColor);
    }

    private static void drawBarRow(VertexConsumer vertices, Matrix4f matrix, int y, int fillWidth, int fillColor) {
        int trackStart = BAR_LEFT - 1;
        int fillEnd = fillWidth > 0 ? BAR_LEFT + fillWidth : trackStart;
        if (fillWidth > 0) {
            rectangle(vertices, matrix, trackStart, y, fillEnd, y + 1, BAR_DEPTH, fillColor);
        }
        if (fillEnd < BAR_RIGHT) {
            rectangle(vertices, matrix, fillEnd, y, BAR_RIGHT, y + 1, BAR_DEPTH, BAR_TRACK);
        }
    }

    private static void rectangle(VertexConsumer vertices, Matrix4f matrix, int left, int top,
                                  int right, int bottom, float depth, int color) {
        vertices.addVertex(matrix, left, top, depth).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, left, bottom, depth).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, right, bottom, depth).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        vertices.addVertex(matrix, right, top, depth).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }

    private record Gauge(Matrix4f matrix, float health, double distanceSquared) {
    }

    private enum HealthBand {
        RED(Gui.HeartType.NORMAL, 0xFFFF1313),
        GREEN(Gui.HeartType.POISIONED, 0xFF8B8712),
        BLACK(Gui.HeartType.WITHERED, 0xFF2B2B2B);

        private final Gui.HeartType heartType;
        private final int fillColor;

        HealthBand(Gui.HeartType heartType, int fillColor) {
            this.heartType = heartType;
            this.fillColor = fillColor;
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
