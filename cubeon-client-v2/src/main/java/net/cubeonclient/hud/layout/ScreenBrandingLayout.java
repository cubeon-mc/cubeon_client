package net.cubeonclient.hud.layout;

public final class ScreenBrandingLayout {
   public static final int SIZE = 24;
   public static final int MARGIN = 8;

   private ScreenBrandingLayout() {
   }

   public static int x(int width) {
      return width - 8 - 24;
   }

   public static int y(int height) {
      return height - 8 - 24;
   }

   public static boolean fits(int width, int height) {
      return width >= 320 && height >= 180;
   }

   public static boolean overlaps(int width, int height, int left, int top, int w, int h) {
      return x(width) < left + w + 8 && x(width) + 24 > left - 8 && y(height) < top + h + 8 && y(height) + 24 > top - 8;
   }

   public static boolean hovered(int mouseX, int mouseY, int left, int top, int w, int h) {
      return mouseX >= left - 8 && mouseX < left + w + 8 && mouseY >= top - 8 && mouseY < top + h + 8;
   }
}
