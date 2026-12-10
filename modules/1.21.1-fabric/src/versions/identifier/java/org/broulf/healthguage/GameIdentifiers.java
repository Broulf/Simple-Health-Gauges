package org.broulf.healthguage;

import net.minecraft.resources.Identifier;

public final class GameIdentifiers {
    private GameIdentifiers() {
    }

    public static Identifier mod(String path) {
        return Identifier.fromNamespaceAndPath("bit_health_gauges", path);
    }

    public static Identifier vanilla(String path) {
        return Identifier.withDefaultNamespace(path);
    }
}
