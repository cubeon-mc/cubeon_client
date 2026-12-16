package net.cubeonclient.hud.layout;

import net.cubeonclient.hud.gui.Fx;
public final class HudControls {
   public static final int SIZE = 20;
   public static final int GAP = 4;
   public static final int HANDLE_SIZE = 10;
   public static final int SELECTION = 0xFF46BA34;

   private HudControls() {
   }

   public static int[] settings(int[] bounds, int screenWidth, int screenHeight) {
      return new int[]{bounds[0], actionY(bounds, screenHeight), 20, 20};
   }

   public static int[] delete(int[] bounds, int screenWidth, int screenHeight) {
      int left = settings(bounds, screenWidth, screenHeight)[0];
      return new int[]{Math.max(left + 20 + 4, bounds[0] + bounds[2] - 20), actionY(bounds, screenHeight), 20, 20};
   }

   private static int actionY(int[] bounds, int screenHeight) {
      return bounds[1] + bounds[3] + 5 + 4;
   }

   public static int[][] chips(int[] bounds, int screenWidth, int screenHeight, int firstWidth, int secondWidth, int height, int gap, boolean beside) {
      int lead = firstWidth > 0 ? firstWidth + gap : 0;
      int total = lead + secondWidth;
      int right = bounds[0] + bounds[2];
      int bottom = bounds[1] + bounds[3];
      int x;
      int y;
      if (beside && right + gap + total <= screenWidth) {
         x = right + gap;
         y = bounds[1] + Math.max(0, (Math.min(bounds[3], height * 2) - height) / 2);
      } else {
         x = bounds[0];
         y = bottom + gap;
         if (y + height > screenHeight) {
            y = bounds[1] - gap - height;
         }
      }

      x = Math.max(0, Math.min(x, screenWidth - total));
      y = Math.max(0, Math.min(y, screenHeight - height));
      return new int[][]{{x, y, firstWidth, height}, {x + lead, y, secondWidth, height}};
   }

   public static int[] handle(int[] bounds, int corner) {
      return handle(bounds, corner, 10);
   }

   public static int[] handle(int[] bounds, int corner, int handleSize) {
      int size = Math.max(1, Math.min(handleSize, Math.min(bounds[2], bounds[3]) / 2));
      return new int[]{bounds[0] + ((corner & 1) == 0 ? 0 : bounds[2] - size), bounds[1] + ((corner & 2) == 0 ? 0 : bounds[3] - size), size, size};
   }

   public static int cornerAt(int[] bounds, double x, double y) {
      return cornerAt(bounds, x, y, 10);
   }

   public static int cornerAt(int[] bounds, double x, double y, int handleSize) {
      for (int corner = 0; corner < 4; corner++) {
         if (contains(handle(bounds, corner, handleSize), x, y)) {
            return corner;
         }
      }

      return -1;
   }

   public static void selection(SquarePanel.Fill renderer, int[] bounds, boolean selected, boolean hovered) {
      selectionOutline(renderer, bounds, selected, hovered);
      if (selected) {
         selectionHandles(renderer, bounds);
      }
   }

   public static void selectionHandles(SquarePanel.Fill renderer, int[] bounds) {
      selectionHandles(renderer, bounds, 10);
   }

   public static void selectionHandles(SquarePanel.Fill renderer, int[] bounds, int handleSize) {
      for (int corner = 0; corner < 4; corner++) {
         int[] handle = handle(bounds, corner, handleSize);
         renderer.rect(handle[0], handle[1], handle[2], handle[3], 0xFF46BA34);
      }
   }

   public static void selectionOutline(SquarePanel.Fill renderer, int[] bounds, boolean selected, boolean hovered) {
      int x = bounds[0];
      int y = bounds[1];
      int w = bounds[2];
      int h = bounds[3];
      int color = HudPanel.thinStroke(selected ? 0xFF46BA34 : (hovered ? Fx.alpha(Fx.GREEN, 160) : 1440210144));
      renderer.rect(x, y, w, 1, color);
      renderer.rect(x, y + h - 1, w, 1, color);
      renderer.rect(x, y + 1, 1, Math.max(0, h - 2), color);
      renderer.rect(x + w - 1, y + 1, 1, Math.max(0, h - 2), color);
   }

   public static boolean contains(int[] bounds, double x, double y) {
      return x >= bounds[0] && x < bounds[0] + bounds[2] && y >= bounds[1] && y < bounds[1] + bounds[3];
   }

   public static int[] bounds(int x, int y, int width, int height, float scale, int offsetX, int offsetY) {
      int left = floorPixel(x - (double)offsetX * scale);
      int top = floorPixel(y - (double)offsetY * scale);
      int right = ceilPixel(x + (double)(width - offsetX) * scale);
      int bottom = ceilPixel(y + (double)(height - offsetY) * scale);
      return new int[]{left, top, right - left, bottom - top};
   }

   static int floorPixel(double value) {
      return (int)Math.floor(value + 0.001);
   }

   static int ceilPixel(double value) {
      return (int)Math.ceil(value - 0.001);
   }
}
