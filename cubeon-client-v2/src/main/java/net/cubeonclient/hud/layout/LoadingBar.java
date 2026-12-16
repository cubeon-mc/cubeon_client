package net.cubeonclient.hud.layout;

public final class LoadingBar {
   private LoadingBar() {
   }

   public static void drawSpans(LoadingBar.Span output, int x, int y, int width, int height, float progress, int opacity) {
      int[] run = new int[4];
      draw((px, py, color) -> {
         if (run[2] > 0 && run[1] == py && run[0] + run[2] == px && run[3] == color) {
            run[2]++;
         } else {
            if (run[2] > 0) {
               output.draw(run[0], run[1], run[2], run[3]);
            }

            run[0] = px;
            run[1] = py;
            run[2] = 1;
            run[3] = color;
         }
      }, x, y, width, height, progress, opacity);
      if (run[2] > 0) {
         output.draw(run[0], run[1], run[2], run[3]);
      }
   }

   public static void draw(LoadingBar.Pixel output, int x, int y, int width, int height, float progress, int opacity) {
      if (width > 0 && height > 0) {
         double radius = height / 2.0;
         double fill = width * Math.max(0.0F, Math.min(1.0F, progress));

         for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
               int track = 0;
               int white = 0;

               for (int sy = 0; sy < 4; sy++) {
                  for (int sx = 0; sx < 4; sx++) {
                     double xx = px + (sx + 0.5) / 4.0;
                     double yy = py + (sy + 0.5) / 4.0;
                     if (inside(xx, yy, width, radius)) {
                        track++;
                        if (xx <= fill && inside(xx, yy, Math.max(height, fill), radius)) {
                           white++;
                        }
                     }
                  }
               }

               if (track != 0) {
                  int shade = 36 + Math.round(219.0F * white / track);
                  int alpha = Math.round(opacity * track / 16.0F);
                  output.draw(x + px, y + py, alpha << 24 | shade << 16 | shade << 8 | shade);
               }
            }
         }
      }
   }

   private static boolean inside(double x, double y, double width, double radius) {
      double center = Math.max(radius, Math.min(width - radius, x));
      return (x - center) * (x - center) + (y - radius) * (y - radius) <= radius * radius;
   }

   public interface Pixel {
      void draw(int var1, int var2, int var3);
   }

   public interface Span {
      void draw(int var1, int var2, int var3, int var4);
   }
}
