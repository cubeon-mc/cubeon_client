package com.cubeon.client.v2;

import com.cubeon.client.hud.screen.ClientUiDraw;
import com.cubeon.client.ui.ClientUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

abstract class MojangShortcutButton extends Button {
    private static final Style ICON_STYLE = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.parse("cubeon-client:material-symbols-rounded")));

    MojangShortcutButton(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        super(box.x(), box.y(), box.width(), box.height(), Component.literal(shortcut.glyph()).withStyle(ICON_STYLE),
                button -> task.run(), ignored -> Component.translatable("gui.narrate.button",
                        Component.translatable(shortcut.label())));
        setTooltip(Tooltip.create(Component.translatable(shortcut.label())));
    }

    protected final void paint(GuiGraphicsExtractor graphics) {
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
        }, getX(), getY(), getWidth(), getHeight(), isActive() && (isHovered() || isFocused()), alpha);
        var font = Minecraft.getInstance().font;
        graphics.centeredText(font, getMessage(), getX() + getWidth() / 2,
                getY() + (getHeight() - font.lineHeight) / 2, ClientUi.alpha(isActive() ? ClientUi.TEXT : ClientUi.DIM, alpha));
    }
}
