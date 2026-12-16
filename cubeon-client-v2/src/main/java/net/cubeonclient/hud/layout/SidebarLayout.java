package net.cubeonclient.hud.layout;

public final class SidebarLayout {
   private SidebarLayout() {
   }

   public static int[] position(int guiWidth, int guiHeight, int width, int height, float nativeScale, float scale) {
      float[] origin = origin(guiWidth, guiHeight, width, height, nativeScale, scale);
      return new int[]{Math.round(origin[0]), Math.round(origin[1])};
   }

   public static float[] origin(int guiWidth, int guiHeight, int width, int height, float nativeScale, float scale) {
      int rowsHeight = Math.max(0, height - 10);
      return new float[]{(guiWidth - 1) * nativeScale - width * scale, guiHeight / 2 * nativeScale + (rowsHeight / 3 - height) * scale};
   }
}
