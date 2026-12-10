package org.broulf.healthguage.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class GaugeRenderTypes {
    private GaugeRenderTypes() {
    }

    static RenderType bar() {
        return RenderType.textBackground();
    }

    static RenderType outline(TextureAtlasSprite sprite) {
        return RenderType.text(sprite.atlasLocation());
    }

    static RenderType fill(TextureAtlasSprite sprite) {
        return RenderType.textPolygonOffset(sprite.atlasLocation());
    }
}
