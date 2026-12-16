package com.cubeon.client.v2;

import com.cubeon.client.hud.screen.ClientUiDraw;
import com.cubeon.client.ui.ClientUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;

abstract class YarnShortcutButton extends ButtonWidget {
    YarnShortcutButton(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        super(box.x(), box.y(), box.width(), box.height(), ShortcutIcon.text(shortcut.glyph()),
                button -> task.run(), ignored -> net.minecraft.text.Text.translatable(
                        "gui.narrate.button", net.minecraft.text.Text.translatable(shortcut.label())));
        setTooltip(Tooltip.of(net.minecraft.text.Text.translatable(shortcut.label())));
    }

    protected final void paint(DrawContext graphics) {
        if (alpha < 0.02f) return;
        HomeMenu.paintShortcut(new ClientUi.Shapes() {
            public void fill(int left, int top, int right, int bottom, int color) {
                graphics.fill(left, top, right, bottom, color);
            }

            public boolean textures() { return true; }

            public void image(String path, int x, int y, int width, int height, int u, int v,
                              int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color) {
                ClientUiDraw.image(graphics, path, x, y, width, height, u, v,
                        regionWidth, regionHeight, textureWidth, textureHeight, color);
            }
        }, getX(), getY(), getWidth(), getHeight(), active && isSelected(), alpha);
        var font = MinecraftClient.getInstance().textRenderer;
        graphics.drawCenteredTextWithShadow(font, getMessage(), getX() + getWidth() / 2,
                getY() + (getHeight() - font.fontHeight) / 2, ClientUi.alpha(active ? ClientUi.TEXT : ClientUi.DIM, alpha));
    }
}
