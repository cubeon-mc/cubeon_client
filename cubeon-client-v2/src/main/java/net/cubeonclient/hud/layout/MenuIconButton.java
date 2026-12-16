package net.cubeonclient.hud.layout;

public final class MenuIconButton {
   public static final int SIZE = Math.round(41.6F);

   private MenuIconButton() {
   }

   public static void draw(SquarePanel.Fill renderer, int x, int y, int size, boolean hovered, boolean pressed) {
      int border = pressed ? -9211021 : (hovered ? -11184811 : -12961222);
      int fill = pressed ? -15724528 : (hovered ? -14277082 : -15329770);
      renderer.rect(x, y, size, 1, border);
      renderer.rect(x, y + size - 1, size, 1, border);
      renderer.rect(x, y + 1, 1, size - 2, border);
      renderer.rect(x + size - 1, y + 1, 1, size - 2, border);
      renderer.rect(x + 1, y + 1, size - 2, size - 2, fill);
   }

   public static int iconColor(boolean hovered) {
      return hovered ? -460552 : -5592406;
   }
}
