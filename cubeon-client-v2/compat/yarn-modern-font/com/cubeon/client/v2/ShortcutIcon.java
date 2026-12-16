package com.cubeon.client.v2;

import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ShortcutIcon {
    private static final Style STYLE = Style.EMPTY.withFont(
            new StyleSpriteSource.Font(Identifier.tryParse("cubeon-client:material-symbols-rounded")));

    private ShortcutIcon() { }

    public static Text text(String glyph) {
        return Text.literal(glyph).setStyle(STYLE);
    }
}
