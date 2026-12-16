package net.cubeonclient.hud.layout;

public final class RoundedHead {
   private RoundedHead() {
   }

   public static void drawSkin(int size, RoundedHead.SkinBand blit) {
      int textureSize = 8 * size;
      draw(size, (cut, y, height) -> {
         int width = size - 2 * cut;
         int v = size + y;
         blit.draw(cut, y, width, height, size + cut, v, textureSize);
         blit.draw(cut, y, width, height, 5 * size + cut, v, textureSize);
      });
   }

   public static void draw(int size, RoundedHead.Band draw) {
      if (size > 0) {
         int start = 0;
         int previous = inset(size, 0);

         for (int y = 1; y <= size; y++) {
            int next = y == size ? -1 : inset(size, y);
            if (next != previous) {
               draw.draw(previous, start, y - start);
               start = y;
               previous = next;
            }
         }
      }
   }

   private static int inset(int size, int y) {
      double radius = size * 0.2;
      double distance = radius - Math.min(y + 0.5, size - y - 0.5);
      return distance <= 0.0 ? 0 : Math.max(0, (int)Math.ceil(radius - Math.sqrt(radius * radius - distance * distance)));
   }

   public interface Band {
      void draw(int var1, int var2, int var3);
   }

   public interface SkinBand {
      void draw(int var1, int var2, int var3, int var4, int var5, int var6, int var7);
   }
}
