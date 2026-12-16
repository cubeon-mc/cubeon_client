package com.cubeon.client.v2;

import com.cubeon.client.ui.ClientUi;
import com.cubeon.client.ui.MenuUi;
import java.util.ArrayList;
import java.util.List;

/** Places Cubeon's icon row in the available space at the top right. */
public final class HomeMenu {
    public record Shortcut(String label, String glyph) { }
    public static final Shortcut SETTINGS = new Shortcut("cubeonclient.menu.title", "\uE8B8");
    public static final Shortcut COSMETICS = new Shortcut("cubeonclient.cosmetics.title", "\uF19E");
    public static final Shortcut CHAT = new Shortcut("cubeonclient.friends.chat_title", "\uE0C9");
    private static final int MARGIN = 8;
    private static final int GAP = 4;
    private static final int EDGE = 20;

    public record Box(int x, int y, int width, int height) {
        boolean overlaps(Box b) {
            return x < b.x + b.width + GAP && x + width + GAP > b.x
                    && y < b.y + b.height + GAP && y + height + GAP > b.y;
        }
    }

    private boolean dirty = true;
    private int width;
    private int height;

    public void invalidate() {
        dirty = true;
    }

    public boolean needsLayout(int width, int height) {
        return dirty || this.width != width || this.height != height;
    }

    public List<Box> layout(int width, int height, List<Box> occupied, int count) {
        this.width = width;
        this.height = height;
        int rowWidth = count * EDGE + (count - 1) * GAP;
        int rightmost = width - MARGIN - rowWidth;
        int leftmost = Math.max(MARGIN, Math.min(width / 2, rightmost));
        for (int y = MARGIN; y + EDGE <= height - MARGIN; y++) {
            for (int x = rightmost; x >= leftmost;) {
                Box row = new Box(x, y, rowWidth, EDGE);
                int next = x;
                for (Box widget : occupied) {
                    if (row.overlaps(widget)) next = Math.min(next, widget.x() - GAP - rowWidth);
                }
                if (next < x) {
                    x = next;
                    continue;
                }
                List<Box> slots = new ArrayList<>(count);
                for (int i = 0; i < count; i++) slots.add(new Box(x + i * (EDGE + GAP), y, EDGE, EDGE));
                return slots;
            }
        }
        return List.of();
    }

    public void placed() {
        dirty = false;
    }

    static void paintShortcut(ClientUi.Shapes canvas, int x, int y, int width, int height, boolean lit, float opacity) {
        MenuUi.panel(canvas, x, y, width, height, 5,
                lit ? ClientUi.SELECTED : ClientUi.SURFACE_HI,
                lit ? ClientUi.ACCENT : ClientUi.BORDER_HI, opacity);
    }
}
