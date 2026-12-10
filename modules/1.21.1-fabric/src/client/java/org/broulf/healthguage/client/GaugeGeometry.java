package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

final class GaugeGeometry {
    private static final float PIXEL_SIZE = 0.022F;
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

    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final float NAME_TAG_SCALE = 0.025F;
    private static final float PLAYER_GAUGE_GAP = 0.125F;

    private GaugeGeometry() {
    }

    static void orient(PoseStack poses, Quaternionf camera, boolean player, boolean extraEars) {
        float gaugeY = 12.0F;
        if (player) {
            float nameTagTop = extraEars ? -11.0F : -1.0F;
            gaugeY = nameTagTop * NAME_TAG_SCALE / PIXEL_SIZE - HEART_SIZE - PLAYER_GAUGE_GAP;
        }
        poses.mulPose(camera);
        poses.scale(PIXEL_SIZE, -PIXEL_SIZE, PIXEL_SIZE);
        poses.translate(-GAUGE_WIDTH / 2.0F, gaugeY, 0.0F);
    }

    static double aboveNameTag(boolean score) {
        return 0.5 + (score ? 9.0F * 1.15F * NAME_TAG_SCALE : 0.0F);
    }

    static void drawHeartSprite(VertexConsumer vertices, Matrix4f matrix, TextureAtlasSprite sprite) {
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        vertices.addVertex(matrix, 0, 0, 0).setColor(0xFFFFFFFF).setUv(u0, v0).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, 0, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u0, v1).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, HEART_SIZE, 0).setColor(0xFFFFFFFF).setUv(u1, v1).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, HEART_SIZE, 0, 0).setColor(0xFFFFFFFF).setUv(u1, v0).setLight(FULL_BRIGHT);
    }

    static void drawBar(VertexConsumer vertices, Matrix4f matrix, float health, float absorption) {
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

    static void drawBarRow(VertexConsumer vertices, Matrix4f matrix, int start, int y,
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
        vertices.addVertex(matrix, left, top, BAR_DEPTH).setColor(color).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, left, bottom, BAR_DEPTH).setColor(color).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, right, bottom, BAR_DEPTH).setColor(color).setLight(FULL_BRIGHT);
        vertices.addVertex(matrix, right, top, BAR_DEPTH).setColor(color).setLight(FULL_BRIGHT);
    }

    enum HealthBand {
        RED("full", 0xFF881414, 0xFF9E1A19, 0xFFD32B2B),
        GREEN("poisoned_full", 0xFF53510B, 0xFF69660E, 0xFF8B8712),
        BLACK("withered_full", 0xFF141414, 0xFF1D1D1D, 0xFF2B2B2B);

        final String spritePath;
        private final int[] barShades;

        HealthBand(String spritePath, int... barShades) {
            this.spritePath = spritePath;
            this.barShades = barShades;
        }

        static HealthBand forHealth(float health) {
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
