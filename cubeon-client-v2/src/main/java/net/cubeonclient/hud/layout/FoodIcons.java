package net.cubeonclient.hud.layout;

import java.util.Arrays;

public final class FoodIcons {
   private static final String[] FOOD = new String[]{
      "  ###    ", " #rrr#   ", "#rwwrr#  ", "#rrrrr#  ", " #rrr#b# ", "  ###bb# ", "     #b# ", "      #  ", "         "
   };
   private static final String[] HEART = new String[]{
      " ## ##   ", "#rr#rr#  ", "#rwrrr#  ", "#rrrrr#  ", " #rrr#   ", "  #r#    ", "   #     ", "         ", "         "
   };
   private static final int[][] RECTANGLES = new int[][]{
      rectangles(FOOD, false, false), rectangles(FOOD, false, true), rectangles(HEART, true, false), rectangles(HEART, true, true)
   };

   private FoodIcons() {
   }

   public static <T> void drawRects(FoodIcons.Rect<T> output, T target, int x, int y, boolean heart, boolean saturation, float from, float to, int alpha) {
      rects(output, target, x, y, heart, saturation, column(from), column(to), alpha);
   }

   public static <T> void drawRectsFromRight(
      FoodIcons.Rect<T> output, T target, int x, int y, boolean heart, boolean saturation, float from, float to, int alpha
   ) {
      rects(output, target, x, y, heart, saturation, 9 - column(to), 9 - column(from), alpha);
   }

   private static <T> void rects(FoodIcons.Rect<T> output, T target, int x, int y, boolean heart, boolean saturation, int left, int right, int alpha) {
      if (left < right) {
         int[] rectangles = RECTANGLES[pictureIndex(heart, saturation)];
         int shade = alpha << 24;

         for (int i = 0; i < rectangles.length; i += 5) {
            int start = Math.max(rectangles[i], left);
            int end = Math.min(rectangles[i + 2], right);
            if (start < end) {
               output.draw(target, x + start, y + rectangles[i + 1], x + end, y + rectangles[i + 3], shade | rectangles[i + 4]);
            }
         }
      }
   }

   private static int pictureIndex(boolean heart, boolean saturation) {
      return (heart ? 2 : 0) | (saturation ? 1 : 0);
   }

   private static int rgb(char c, boolean heart, boolean saturation) {
      if (c != ' ' && (!saturation || c == '#')) {
         return saturation ? 14074673 : (c == 35 ? 2101260 : (c == 119 ? 16767151 : (c == 98 ? 14206621 : (heart ? 15606841 : 12142384))));
      } else {
         return -1;
      }
   }

   private static int[] rectangles(String[] rows, boolean heart, boolean saturation) {
      int[] strips = new int[324];
      int stripCount = 0;

      for (int py = 0; py < 9; py++) {
         int px = 0;

         while (px < 9) {
            int rgb = rgb(rows[py].charAt(px), heart, saturation);
            if (rgb < 0) {
               px++;
            } else {
               int end = px + 1;

               while (end < 9 && rgb(rows[py].charAt(end), heart, saturation) == rgb) {
                  end++;
               }

               strips[stripCount * 4] = px;
               strips[stripCount * 4 + 1] = py;
               strips[stripCount * 4 + 2] = end;
               strips[stripCount * 4 + 3] = rgb;
               stripCount++;
               px = end;
            }
         }
      }

      boolean[] joined = new boolean[stripCount];
      int[] rectangles = new int[stripCount * 5];
      int count = 0;

      for (int s = 0; s < stripCount; s++) {
         if (!joined[s]) {
            int left = strips[s * 4];
            int top = strips[s * 4 + 1];
            int right = strips[s * 4 + 2];
            int rgb = strips[s * 4 + 3];
            int bottom = top + 1;

            for (int t = s + 1; t < stripCount; t++) {
               if (!joined[t] && strips[t * 4 + 1] == bottom && strips[t * 4] == left && strips[t * 4 + 2] == right && strips[t * 4 + 3] == rgb) {
                  joined[t] = true;
                  bottom++;
               }
            }

            rectangles[count++] = left;
            rectangles[count++] = top;
            rectangles[count++] = right;
            rectangles[count++] = bottom;
            rectangles[count++] = rgb;
         }
      }

      return Arrays.copyOf(rectangles, count);
   }

   public static void drawStrips(FoodIcons.Strip output, int x, int y, boolean heart, boolean saturation, float from, float to, int alpha) {
      strips(output, x, y, heart, saturation, column(from), column(to), alpha);
   }

   public static void drawStripsFromRight(FoodIcons.Strip output, int x, int y, boolean heart, boolean saturation, float from, float to, int alpha) {
      strips(output, x, y, heart, saturation, 9 - column(to), 9 - column(from), alpha);
   }

   private static int column(float value) {
      return Math.round(Math.max(0.0F, Math.min(2.0F, value)) * 4.5F);
   }

   private static void strips(final FoodIcons.Strip output, int x, int y, boolean heart, boolean saturation, int left, int right, int alpha) {
      final int[] run = new int[]{0, 0, 0, 0, 0};
      columns(new FoodIcons.Pixel() {
         @Override
         public void draw(int px, int py, int color) {
            if (run[0] == 1 && run[2] == py && run[3] == px && run[4] == color) {
               run[3] = px + 1;
            } else {
               if (run[0] == 1) {
                  output.draw(run[1], run[2], run[3], run[4]);
               }

               run[0] = 1;
               run[1] = px;
               run[2] = py;
               run[3] = px + 1;
               run[4] = color;
            }
         }
      }, x, y, heart, saturation, left, right, alpha);
      if (run[0] == 1) {
         output.draw(run[1], run[2], run[3], run[4]);
      }
   }

   public static void draw(FoodIcons.Pixel output, int x, int y, boolean heart, boolean saturation, float from, float to, int alpha) {
      columns(output, x, y, heart, saturation, column(from), column(to), alpha);
   }

   private static void columns(FoodIcons.Pixel output, int x, int y, boolean heart, boolean saturation, int left, int right, int alpha) {
      String[] rows = heart ? HEART : FOOD;

      for (int py = 0; py < 9; py++) {
         for (int px = left; px < right; px++) {
            char c = rows[py].charAt(px);
            if (c != ' ' && (!saturation || c == '#')) {
               int rgb = saturation ? 14074673 : (c == '#' ? 2101260 : (c == 'w' ? 16767151 : (c == 'b' ? 14206621 : (heart ? 15606841 : 12142384))));
               output.draw(x + px, y + py, alpha << 24 | rgb);
            }
         }
      }
   }

   public interface Pixel {
      void draw(int var1, int var2, int var3);
   }

   public interface Rect<T> {
      void draw(T var1, int var2, int var3, int var4, int var5, int var6);
   }

   public interface Strip {
      void draw(int var1, int var2, int var3, int var4);
   }
}
