package net.cubeonclient.hud.performance;

public final class FastPulseSectionVisibility {
   private final FastPulseBoundedCache<FastPulseSectionVisibility.Region, Boolean> cache = new FastPulseBoundedCache<>(512, false);

   public static FastPulseSectionVisibility.Region region(double x0, double y0, double z0, double x1, double y1, double z1) {
      if (!valid(x0) || !valid(y0) || !valid(z0) || !valid(x1) || !valid(y1) || !valid(z1)) {
         return null;
      } else if (!(x1 < x0) && !(y1 < y0) && !(z1 < z0)) {
         int a = (int)Math.floor((x0 - 0.5) / 16.0);
         int b = (int)Math.floor((y0 - 0.5) / 16.0);
         int c = (int)Math.floor((z0 - 0.5) / 16.0);
         int d = (int)Math.floor((x1 + 0.5) / 16.0);
         int e = (int)Math.floor((y1 + 0.5) / 16.0);
         int f = (int)Math.floor((z1 + 0.5) / 16.0);
         return (long)(d - a + 1) * (e - b + 1) * (f - c + 1) > 64L ? null : new FastPulseSectionVisibility.Region(a, b, c, d, e, f);
      } else {
         return null;
      }
   }

   private static boolean valid(double value) {
      return Double.isFinite(value) && Math.abs(value) <= 3.0E7;
   }

   public boolean visible(Object renderer, long frame, FastPulseSectionVisibility.Region region, FastPulseSectionVisibility.Query query) {
      if (renderer != null && region != null) {
         Boolean hit = this.cache.get(region, renderer, frame);
         if (hit != null) {
            return hit;
         }

         boolean result = query.visible(region);
         this.cache.put(region, renderer, frame, result);
         return result;
      } else {
         return true;
      }
   }

   @FunctionalInterface
   public interface Query {
      boolean visible(FastPulseSectionVisibility.Region var1);
   }

   public record Region(int x0, int y0, int z0, int x1, int y1, int z1) {
   }
}
