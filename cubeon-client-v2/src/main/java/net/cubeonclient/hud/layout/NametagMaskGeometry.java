package net.cubeonclient.hud.layout;

public final class NametagMaskGeometry {
   private NametagMaskGeometry() {
   }

   public static int corners(
      double x, double y, double z, int nameWidth, int scoreWidth, float rightX, float rightY, float rightZ, float upX, float upY, float upZ, float[] out
   ) {
      int lines = scoreWidth > 0 ? 2 : 1;

      for (int line = 0; line < lines; line++) {
         boolean score = line == 1;
         float half = ((score ? scoreWidth : nameWidth) / 2.0F + 1.0F) * 0.025F;
         float lift = !score && lines == 2 ? 0.25875F : 0.0F;

         for (int corner = 0; corner < 4; corner++) {
            float side = (corner & 1) == 0 ? -half : half;
            float rise = ((corner & 2) == 0 ? -9 : 1) * 0.025F;
            int at = (line * 4 + corner) * 3;
            out[at] = (float)x + rightX * side + upX * rise;
            out[at + 1] = (float)y + lift + rightY * side + upY * rise;
            out[at + 2] = (float)z + rightZ * side + upZ * rise;
         }
      }

      return lines * 4;
   }
}
