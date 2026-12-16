package net.cubeonclient.hud.layout;

public final class MultiplayerHeader {
   public static final int BUTTON_WIDTH = 64;
   public static final int BUTTON_HEIGHT = 20;
   public static final int BUTTON_Y = 6;
   public static final int TITLE_Y = 12;

   private MultiplayerHeader() {
   }

   public static int buttonX(int width) {
      return Math.max(8, width - 64 - 8);
   }

   public static int titleWidth(int width) {
      return Math.max(1, buttonX(width) - 16);
   }

   public static int titleCenter(int width, int textWidth) {
      return Math.min(width / 2, buttonX(width) - 8 - textWidth / 2);
   }
}
