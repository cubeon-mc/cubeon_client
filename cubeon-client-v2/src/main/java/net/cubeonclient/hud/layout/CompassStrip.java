package net.cubeonclient.hud.layout;

public final class CompassStrip {
   public static final int WIDTH = 240;
   public static final int HEIGHT = 30;
   private static final String[] DIRECTIONS = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
   private static final float PIXELS_PER_DEGREE = 1.6F;

   private CompassStrip() {
   }

   public static float normalize(float yaw) {
      return (yaw % 360.0F + 360.0F) % 360.0F;
   }

   public static float interpolate(float previous, float current, float partialTick) {
      float delta = normalize(current - previous + 180.0F) - 180.0F;
      return normalize(previous + delta * Math.max(0.0F, Math.min(1.0F, partialTick)));
   }

   public static String direction(int yaw) {
      return DIRECTIONS[Math.floorMod(yaw, 360) / 45];
   }

   public static void draw(CompassStrip.Renderer renderer, float yaw, int x, int y) {
      float heading = normalize(yaw);
      int first = (int)Math.floor((heading - 75.0F) / 15.0F) * 15;

      for (int degree = first; degree <= heading + 75.0F + 15.0F; degree += 15) {
         float px = x + 120.0F + (degree - heading) * 1.6F;
         float edge = Math.min(px - x, x + 240 - px);
         float fade = Math.max(0.0F, Math.min(1.0F, edge / 40.0F));
         if (!(fade <= 0.0F)) {
            int color = Math.max(4, Math.round(255.0F * fade)) << 24 | 16777215;
            if (Math.floorMod(degree, 45) == 0) {
               float scale = Math.floorMod(degree, 90) == 0 ? 1.6F : 1.05F;
               renderer.text(direction(degree), px, y + 7, scale, color);
            } else {
               renderer.rect(px - 0.35F, y + 11, 0.7F, 5.0F, color);
            }

            renderer.text(Integer.toString(Math.floorMod(degree, 360)), px, y + 23, 0.65F, color);
         }
      }

      for (int row = 0; row < 4; row++) {
         renderer.rect(x + 120.0F - 4.0F + row, y + 1 + row, 8 - row * 2, 1.0F, -1);
      }
   }

   public interface Renderer {
      void text(String var1, float var2, float var3, float var4, int var5);

      void rect(float var1, float var2, float var3, float var4, int var5);
   }
}
