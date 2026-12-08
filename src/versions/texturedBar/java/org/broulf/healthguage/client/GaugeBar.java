package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.broulf.healthguage.GameIdentifiers;
import org.joml.Matrix4f;

final class GaugeBar {
    private GaugeBar() {
    }

    static RenderType renderType() {
        // The world text pipeline still supplies depth testing and fog for these solid quads.
        return RenderTypes.text(GameIdentifiers.mod("textures/solid_white.png"));
    }

    static void vertex(VertexConsumer vertices, Matrix4f matrix, float x, float y, float z, int color, int light) {
        vertices.addVertex(matrix, x, y, z).setColor(color).setUv(0.5F, 0.5F).setLight(light);
    }
}
