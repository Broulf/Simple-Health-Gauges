package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.broulf.healthguage.GameIdentifiers;
import org.joml.Matrix4f;

public final class ImmediateGaugeRenderer {
    private static final List<Gauge> GAUGES = new ArrayList<>();
    private static HealthGaugeConfig frameConfig;

    private ImmediateGaugeRenderer() {
    }

    public static void begin() {
        GAUGES.clear();
        frameConfig = HealthGaugeConfig.current();
    }

    public static HealthGaugeConfig frameConfig() {
        return frameConfig;
    }

    public static void collect(GaugeSample sample, PoseStack poses, boolean score, boolean extraEars) {
        Vec3 attachment = sample.attachment();
        poses.pushPose();
        try {
            poses.translate(attachment.x, attachment.y + GaugeGeometry.aboveNameTag(score), attachment.z);
            GaugeGeometry.orient(poses, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation(),
                    sample.player(), extraEars);
            GAUGES.add(new Gauge(new Matrix4f(poses.last().pose()), sample));
        } finally {
            poses.popPose();
        }
    }

    public static void draw() {
        int count = Math.min(frameConfig.maxDisplays(), GAUGES.size());
        frameConfig = null;
        if (count < GAUGES.size()) {
            GAUGES.sort(Comparator.comparingDouble(gauge -> gauge.sample.distanceSquared()));
        }
        if (count > 0) {
            drawGauges(count);
        }
        GAUGES.clear();
    }

    private static void drawGauges(int count) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType barType = RenderType.textBackground();
        VertexConsumer bars = buffers.getBuffer(barType);
        for (int i = 0; i < count; i++) {
            Gauge gauge = GAUGES.get(i);
            GaugeGeometry.drawBar(bars, gauge.matrix, gauge.sample.health(), gauge.sample.absorption());
        }
        buffers.endBatch(barType);

        TextureAtlasSprite outline = sprite("container");
        RenderType outlineType = RenderType.text(outline.atlasLocation());
        VertexConsumer outlines = buffers.getBuffer(outlineType);
        for (int i = 0; i < count; i++) {
            GaugeGeometry.drawHeartSprite(outlines, GAUGES.get(i).matrix, outline);
        }
        buffers.endBatch(outlineType);

        RenderType fillType = RenderType.textPolygonOffset(outline.atlasLocation());
        VertexConsumer fills = buffers.getBuffer(fillType);
        for (int i = 0; i < count; i++) {
            Gauge gauge = GAUGES.get(i);
            TextureAtlasSprite fill = sprite(GaugeGeometry.HealthBand.forHealth(gauge.sample.health()).spritePath);
            GaugeGeometry.drawHeartSprite(fills, gauge.matrix, fill);
        }
        buffers.endBatch(fillType);
    }

    private static TextureAtlasSprite sprite(String path) {
        return Minecraft.getInstance().getGuiSprites().getSprite(GameIdentifiers.vanilla("hud/heart/" + path));
    }

    private record Gauge(Matrix4f matrix, GaugeSample sample) {
    }
}
