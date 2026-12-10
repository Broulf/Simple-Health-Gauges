package org.broulf.healthguage.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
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

    private static final ContextKey<Gauge> GAUGE =
            new ContextKey<>(Identifier.fromNamespaceAndPath(BitHealthGauges.MODID, "gauge"));
    private static final Comparator<Gauge> BY_DISTANCE = Comparator.comparingDouble(Gauge::distanceSquared);

    private HealthGaugeRenderer() {
    }

    @SubscribeEvent
    public static void registerRenderStateModifier(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {},
                HealthGaugeRenderer::extractGauge);
    }

    private static void extractGauge(Entity candidate, EntityRenderState state) {
        if (!(candidate instanceof LivingEntity entity) || !(entity instanceof Mob || entity instanceof Player)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || entity.level() != minecraft.level || minecraft.options.hideGui
                || HealthGaugeConfig.MAX_DISPLAYS.get() == 0) {
            return;
        }

        double distance = HealthGaugeConfig.RENDER_DISTANCE.get();
        if (state.distanceToCameraSq > distance * distance || entity.isSpectator()
                || entity.isInvisibleTo(minecraft.player)) {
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
                .getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(state.partialTick));
        if (attachment == null) {
            attachment = new Vec3(0.0, entity.getBbHeight(), 0.0);
        }

        // Match the same entity offset and score line spacing used by the vanilla name tag.
        Vec3 position = minecraft.getEntityRenderDispatcher().getRenderer(state).getRenderOffset(state)
                .add(attachment.x, attachment.y + 0.5, attachment.z)
                .add(state.x, state.y, state.z);
        float gaugeY = 12.0F;
        if (entity instanceof Player) {
            if (state.scoreText != null) {
                position = position.add(0.0, 9.0F * 1.15F * NAME_TAG_SCALE, 0.0);
            }
            float nameTagTop = state instanceof AvatarRenderState avatar && avatar.showExtraEars ? -11.0F : -1.0F;
            gaugeY = nameTagTop * NAME_TAG_SCALE / PIXEL_SIZE - HEART_SIZE - PLAYER_GAUGE_GAP;
        }
        state.setRenderData(GAUGE, new Gauge(position, gaugeY, health, absorption, state.distanceToCameraSq));
    }

    @SubscribeEvent
    public static void submitGauges(SubmitCustomGeometryEvent event) {
        List<Gauge> gauges = new ArrayList<>();
        for (EntityRenderState state : event.getLevelRenderState().entityRenderStates) {
            Gauge gauge = state.getRenderData(GAUGE);
            if (gauge != null) {
                gauges.add(gauge);
            }
        }
        if (gauges.isEmpty()) {
            return;
        }

        int count = Math.min(HealthGaugeConfig.MAX_DISPLAYS.get(), gauges.size());
        if (count < gauges.size()) {
            gauges.sort(BY_DISTANCE);
        }

        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        TextureAtlasSprite outline = atlas.getSprite(Gui.HeartType.CONTAINER.getSprite(false, false, false));
        RenderType barType = RenderTypes.textBackground();
        RenderType outlineType = RenderTypes.text(outline.atlasLocation());
        // Draw the heart fill after the outline and bias its depth toward the camera.
        RenderType fillType = RenderTypes.textPolygonOffset(outline.atlasLocation());
        SubmitNodeCollector submitter = event.getSubmitNodeCollector();
        CameraRenderState camera = event.getLevelRenderState().cameraRenderState;
        PoseStack poses = event.getPoseStack();
        for (int index = 0; index < count; index++) {
            Gauge gauge = gauges.get(index);
            TextureAtlasSprite fill = atlas.getSprite(HealthBand.forHealth(gauge.health()).heartType
                    .getSprite(false, false, false));
            Vec3 position = gauge.position().subtract(camera.pos);
            poses.pushPose();
            poses.translate(position.x, position.y, position.z);
            poses.mulPose(camera.orientation);
            poses.scale(PIXEL_SIZE, -PIXEL_SIZE, PIXEL_SIZE);
            poses.translate(-GAUGE_WIDTH / 2.0F, gauge.gaugeY(), 0.0F);
            submitter.submitCustomGeometry(poses, barType,
                    (pose, vertices) -> drawBar(vertices, pose.pose(), gauge.health(), gauge.absorption()));
            submitter.order(1).submitCustomGeometry(poses, outlineType,
                    (pose, vertices) -> drawHeartSprite(vertices, pose.pose(), outline));
            submitter.order(2).submitCustomGeometry(poses, fillType,
                    (pose, vertices) -> drawHeartSprite(vertices, pose.pose(), fill));
            poses.popPose();
        }
    }

    private static void drawHeartSprite(VertexConsumer vertices, Matrix4f matrix, TextureAtlasSprite sprite) {
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        vertices.addVertex(matrix, 0, 0, 0).setColor(0xFFFFFFFF).setUv(u0, v0).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, 0, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u0, v1).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u1, v1).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, 0, 0).setColor(0xFFFFFFFF).setUv(u1, v0).setLight(LightCoordsUtil.FULL_BRIGHT);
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
        vertices.addVertex(matrix, left, top, BAR_DEPTH).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, left, bottom, BAR_DEPTH).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, right, bottom, BAR_DEPTH).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
        vertices.addVertex(matrix, right, top, BAR_DEPTH).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private record Gauge(Vec3 position, float gaugeY, float health, float absorption, double distanceSquared) {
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
