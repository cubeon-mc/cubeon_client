package com.cubeon.client.v2;

import net.minecraft.client.gui.DrawContext;

public final class ShortcutButton extends YarnShortcutButton {
    public ShortcutButton(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        super(box, shortcut, task);
    }

    @Override
    protected void renderWidget(DrawContext graphics, int mouseX, int mouseY, float delta) {
        paint(graphics);
    }
}
