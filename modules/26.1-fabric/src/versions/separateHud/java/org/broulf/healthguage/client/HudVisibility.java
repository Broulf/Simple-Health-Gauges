package org.broulf.healthguage.client;

import net.minecraft.client.Minecraft;

final class HudVisibility {
    private HudVisibility() {
    }

    static boolean isHidden(Minecraft minecraft) {
        return minecraft.gui.hud.isHidden();
    }
}
