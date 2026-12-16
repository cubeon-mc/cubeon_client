package net.cubeonclient.hud.layout;

public final class SquarePanel {
   private SquarePanel() {
   }

   public static void fill(SquarePanel.Fill renderer, int x, int y, int width, int height, int legacyInset, int color) {
      int inset = Math.max(0, Math.min(legacyInset, Math.min(width, height) / 2));
      renderer.rect(x + inset, y, width - inset * 2, height, color);
      renderer.rect(x, y + inset, width, height - inset * 2, color);

      for (int row = 0; row < inset; row++) {
         renderer.rect(x, y + row, width, 1, color);
         renderer.rect(x, y + height - row - 1, width, 1, color);
      }
   }

   @FunctionalInterface
   public interface Fill {
      void rect(int var1, int var2, int var3, int var4, int var5);
   }
}
