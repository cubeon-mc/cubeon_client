package net.cubeonclient.hud.port;

import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.font.TextRenderable;

/** Bridge 1.21.11's separate glyph/effect callbacks to the shared text collectors. */
public abstract class LegacyGlyphVisitor implements GlyphVisitor {
    public abstract void acceptRenderable(TextRenderable renderable);

    @Override
    public final void acceptGlyph(TextRenderable.Styled glyph) {
        acceptRenderable(glyph);
    }

    @Override
    public final void acceptEffect(TextRenderable effect) {
        acceptRenderable(effect);
    }

    public static void submit(GlyphVisitor visitor, TextRenderable renderable) {
        if (renderable instanceof TextRenderable.Styled glyph) {
            visitor.acceptGlyph(glyph);
        } else {
            visitor.acceptEffect(renderable);
        }
    }
}
