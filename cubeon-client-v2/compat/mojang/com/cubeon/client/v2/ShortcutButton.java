package com.cubeon.client.v2;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ShortcutButton extends MojangShortcutButton {
    public ShortcutButton(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        super(box, shortcut, task);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        paint(graphics);
    }
}
