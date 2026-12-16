package net.cubeonclient.hud.performance;

public record ExperimentalParticlePoint(double x, double y, double z, int sectionX, int sectionY, int sectionZ) {
   public static ExperimentalParticlePoint interpolate(double x0, double y0, double z0, double x1, double y1, double z1, float partialTick) {
      if (Float.isFinite(partialTick)
         && !(partialTick < 0.0F)
         && !(partialTick > 1.0F)
         && valid(x0)
         && valid(y0)
         && valid(z0)
         && valid(x1)
         && valid(y1)
         && valid(z1)) {
         double x = x0 + (x1 - x0) * partialTick;
         double y = y0 + (y1 - y0) * partialTick;
         double z = z0 + (z1 - z0) * partialTick;
         return new ExperimentalParticlePoint(x, y, z, section(x), section(y), section(z));
      } else {
         return null;
      }
   }

   private static boolean valid(double value) {
      return Double.isFinite(value) && Math.abs(value) <= 3.0E7;
   }

   private static int section(double value) {
      return (int)Math.floor(value / 16.0);
   }
}
