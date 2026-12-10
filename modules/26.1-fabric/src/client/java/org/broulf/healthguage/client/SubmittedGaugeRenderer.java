package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.phys.Vec3;
import org.broulf.healthguage.GameIdentifiers;

public final class SubmittedGaugeRenderer {
    private SubmittedGaugeRenderer() {
    }

    public static void submit(PoseStack poses, LevelRenderState level, SubmitNodeCollector submitter) {
        List<Gauge> gauges = new ArrayList<>();
        for (EntityRenderState state : level.entityRenderStates) {
            GaugeSample sample = ((GaugeRenderState) state).simpleHealthGauges$sample();
            if (sample != null) {
                gauges.add(new Gauge(state, sample));
            }
        }
        int count = Math.min(HealthGaugeConfig.current().maxDisplays(), gauges.size());
        if (count == 0) {
            return;
        }
        if (count < gauges.size()) {
            gauges.sort(Comparator.comparingDouble(gauge -> gauge.sample.distanceSquared()));
        }

        Minecraft minecraft = Minecraft.getInstance();
        TextureAtlas atlas = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        TextureAtlasSprite outline = sprite(atlas, "container");
        var barType = GaugeBar.renderType();
        var outlineType = RenderTypes.text(outline.atlasLocation());
        var fillType = RenderTypes.textPolygonOffset(outline.atlasLocation());
        for (int i = 0; i < count; i++) {
            Gauge gauge = gauges.get(i);
            EntityRenderState state = gauge.state;
            GaugeSample sample = gauge.sample;
            Vec3 attachment = sample.attachment();
            boolean score = sample.player() && state.scoreText != null;
            Vec3 position = minecraft.getEntityRenderDispatcher().getRenderer(state).getRenderOffset(state)
                    .add(attachment.x, attachment.y + GaugeGeometry.aboveNameTag(score),
                            attachment.z)
                    .add(state.x, state.y, state.z)
                    .subtract(level.cameraRenderState.pos);
            boolean extraEars = state instanceof AvatarRenderState avatar && avatar.showExtraEars;
            TextureAtlasSprite fill = sprite(atlas, GaugeGeometry.HealthBand.forHealth(sample.health()).spritePath);
            poses.pushPose();
            try {
                poses.translate(position.x, position.y, position.z);
                GaugeGeometry.orient(poses, level.cameraRenderState.orientation, sample.player(), extraEars);
                submitter.submitCustomGeometry(poses, barType,
                        (pose, vertices) -> GaugeGeometry.drawBar(vertices, pose.pose(), sample.health(), sample.absorption()));
                submitter.order(1).submitCustomGeometry(poses, outlineType,
                        (pose, vertices) -> GaugeGeometry.drawHeartSprite(vertices, pose.pose(), outline));
                submitter.order(2).submitCustomGeometry(poses, fillType,
                        (pose, vertices) -> GaugeGeometry.drawHeartSprite(vertices, pose.pose(), fill));
            } finally {
                poses.popPose();
            }
        }
    }

    private static TextureAtlasSprite sprite(TextureAtlas atlas, String path) {
        return atlas.getSprite(GameIdentifiers.vanilla("hud/heart/" + path));
    }

    private record Gauge(EntityRenderState state, GaugeSample sample) {
    }
}
