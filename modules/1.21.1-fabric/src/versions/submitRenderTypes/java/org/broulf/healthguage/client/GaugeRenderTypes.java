package org.broulf.healthguage.client;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class GaugeRenderTypes {
    private GaugeRenderTypes() {
    }

    static RenderType bar() {
        return RenderTypes.textBackground();
    }

    static RenderType outline(TextureAtlasSprite sprite) {
        return RenderTypes.text(sprite.atlasLocation());
    }

    static RenderType fill(TextureAtlasSprite sprite) {
        return RenderTypes.textPolygonOffset(sprite.atlasLocation());
    }
}
