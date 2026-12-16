package com.cubeon.client.v2;

import com.cubeon.client.hud.screen.SkinLibraryScreen;
import net.cubeonclient.hud.gui.screens.ClickGUIScreen;
import net.cubeonclient.hud.gui.screens.SocialsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class MenuActions {
    private MenuActions() { }

    public static void settings(Screen parent) {
        Minecraft.getInstance().gui.setScreen(ClickGUIScreen.openFresh());
    }

    public static void cosmetics(Screen parent) {
        SkinLibraryScreen.open(parent);
    }

    public static void chat(Screen parent) {
        SocialsScreen.open(parent);
    }
}
