package org.broulf.healthguage;

import net.minecraft.resources.ResourceLocation;

public final class GameIdentifiers {
    private GameIdentifiers() {
    }

    public static ResourceLocation mod(String path) {
        return ResourceLocation.fromNamespaceAndPath("bit_health_gauges", path);
    }

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
