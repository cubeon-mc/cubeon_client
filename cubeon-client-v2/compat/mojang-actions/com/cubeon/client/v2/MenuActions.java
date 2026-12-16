package com.cubeon.client.v2;

import com.cubeon.client.hud.screen.CubeonHudMenuScreen;
import com.cubeon.client.hud.screen.FriendsChatScreen;
import com.cubeon.client.hud.screen.SkinLibraryScreen;
import com.cubeon.client.ui.MenuLayout;
import net.minecraft.client.gui.screens.Screen;

public final class MenuActions {
    private MenuActions() { }

    public static void settings(Screen parent) {
        CubeonHudMenuScreen.openPage(MenuLayout.Page.MODS, parent);
    }

    public static void cosmetics(Screen parent) {
        SkinLibraryScreen.open(parent);
    }

    public static void chat(Screen parent) {
        FriendsChatScreen.open(parent);
    }
}
