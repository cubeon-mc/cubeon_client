package net.cubeonclient.hud.layout;

public final class HudPanel {
   public static final int FILL = -1726605802;
   public static final int TEXT = -1;
   public static final int BORDER = 1440210144;
   public static final int OPACITY = 153;
   public static final int PADDING_X = 5;
   public static final int PADDING_Y = 4;
   public static final int RADIUS = 4;

   private HudPanel() {
   }

   public static int[] pixelBounds(int x, int y, int width, int height, float pixels, float originX, float originY, float density) {
      int left = Math.round(HudControls.floorPixel((originX + (double)x * pixels) / density) * density);
      int top = Math.round(HudControls.floorPixel((originY + (double)y * pixels) / density) * density);
      int right = Math.round(HudControls.ceilPixel((originX + (double)(x + width) * pixels) / density) * density);
      int bottom = Math.round(HudControls.ceilPixel((originY + (double)(y + height) * pixels) / density) * density);
      return new int[]{left, top, right - left, bottom - top};
   }

   public static void draw(SquarePanel.Fill renderer, int x, int y, int width, int height, int fill, int border) {
      draw(renderer, x, y, width, height, fill, border, RADIUS);
   }

   public static int thinStroke(int color) {
      return color & 16777215 | (color >>> 24) / 2 << 24;
   }

   public static void draw(SquarePanel.Fill renderer, int x, int y, int width, int height, int fill, int border, int cornerRadius) {
      if (width > 0 && height > 0) {
         int radius = Math.min(cornerRadius, Math.min(width, height) / 2);

         for (int row = 0; row < height; row++) {
            if (width > 2 && row >= Math.max(1, radius) && row < height - Math.max(1, radius)) {
               int middle = height - Math.max(1, radius) - row;
               renderer.rect(x, y + row, 1, middle, border);
               renderer.rect(x + 1, y + row, Math.max(0, width - 2), middle, fill);
               renderer.rect(x + width - 1, y + row, 1, middle, border);
               row += middle - 1;
            } else {
               int inset = inset(row, height, radius);
               int left = x + inset;
               int span = width - inset * 2;
               if (row != 0 && row != height - 1 && span > 2) {
                  int edge = Math.max(1, Math.max(inset(row - 1, height, radius), inset(row + 1, height, radius)) - inset);
                  renderer.rect(left, y + row, edge, 1, border);
                  renderer.rect(left + edge, y + row, span - edge * 2, 1, fill);
                  renderer.rect(left + span - edge, y + row, edge, 1, border);
               } else {
                  renderer.rect(left, y + row, span, 1, border);
               }
            }
         }
      }
   }

   private static int inset(int row, int height, int radius) {
      int edge = Math.min(row, height - row - 1);
      if (edge >= radius) {
         return 0;
      }

      double distance = radius - edge - 0.5;
      return Math.max(0, (int)Math.ceil(radius - Math.sqrt(radius * radius - distance * distance) - 0.5));
   }
}
