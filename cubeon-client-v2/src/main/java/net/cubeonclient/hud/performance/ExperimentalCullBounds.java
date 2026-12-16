package net.cubeonclient.hud.performance;

import net.minecraft.world.phys.AABB;

public final class ExperimentalCullBounds {
   public static final boolean ENABLED = Boolean.getBoolean("cubeonclient.experimental.cullBounds");
   public static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   public static long hits;
   public static long misses;
   private AABB source;
   private AABB result;
   private long amount;

   public AABB get(AABB box, double inflation) {
      if (box == this.source && this.amount == Double.doubleToRawLongBits(inflation)) {
         if (DIAGNOSTICS) {
            hits++;
         }

         return this.result;
      } else {
         return null;
      }
   }

   public void put(AABB box, double inflation, AABB inflated) {
      this.source = box;
      this.amount = Double.doubleToRawLongBits(inflation);
      this.result = inflated;
      if (DIAGNOSTICS) {
         misses++;
      }
   }

   public interface Owner {
      ExperimentalCullBounds cubeonclient$cullBounds();
   }
}
