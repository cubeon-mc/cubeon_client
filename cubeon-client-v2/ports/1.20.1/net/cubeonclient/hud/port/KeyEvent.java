package net.cubeonclient.hud.port;

import net.minecraft.client.gui.screens.Screen;

public record KeyEvent(int key, int scancode, int modifiers) {
 public boolean isEscape(){return key==256;}
    public boolean hasControlDownWithQuirk() { return Screen.hasControlDown(); }
    public boolean hasShiftDown() { return (modifiers & 1) != 0; }
    public boolean hasAltDown() { return (modifiers & 4) != 0; }
    public boolean isSelectAll() { return Screen.isSelectAll(key); }
    public boolean isCopy() { return Screen.isCopy(key); }
    public boolean isPaste() { return Screen.isPaste(key); }
    public boolean isCut() { return Screen.isCut(key); }
    public int input() { return key; }
}
