package com.cubeon.client.hud.screen;

import net.cubeonclient.hud.gui.CubeOnFonts;
import net.minecraft.network.chat.Component;

/** Use the same Inter face as the rest of the Cubeon Client menus. */
final class ClientUiFont {
    private ClientUiFont() { }
    static Component text(String value) { return CubeOnFonts.gui(value); }
}
