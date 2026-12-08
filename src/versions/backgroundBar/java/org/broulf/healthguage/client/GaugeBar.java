package org.broulf.healthguage.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;

final class GaugeBar {
    private GaugeBar() {
    }

    static RenderType renderType() {
        return RenderTypes.textBackground();
    }

    static void vertex(VertexConsumer vertices, Matrix4f matrix, float x, float y, float z, int color, int light) {
        vertices.addVertex(matrix, x, y, z).setColor(color).setLight(light);
    }
}
