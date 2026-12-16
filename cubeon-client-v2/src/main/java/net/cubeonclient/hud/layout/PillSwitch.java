package net.cubeonclient.hud.layout;

public final class PillSwitch {
   private PillSwitch() {
   }

   public static void capsule(PillSwitch.Fill fill, int x, int y, int width, int height, int color) {
      double radius = height / 2.0;

      for (int row = 0; row < height; row++) {
         double dy = row + 0.5 - radius;
         int inset = (int)Math.round(radius - Math.sqrt(radius * radius - dy * dy));
         fill.rect(x + inset, y + row, width - inset * 2, 1, color);
      }
   }

   @FunctionalInterface
   public interface Fill {
      void rect(int var1, int var2, int var3, int var4, int var5);
   }
}
