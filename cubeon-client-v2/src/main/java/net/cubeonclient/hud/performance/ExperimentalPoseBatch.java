package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;

public final class ExperimentalPoseBatch {
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.poolDiagnostics");
   public static long copies;
   public static long reuses;
   public static long completions;
   private final ArrayList<Pose> snapshots = new ArrayList<>();
   private final int limit;
   private int used;

   public ExperimentalPoseBatch(int limit) {
      if (limit < 0) {
         throw new IllegalArgumentException("Negative limit");
      }

      this.limit = limit;
   }

   public Pose snapshot(Pose source) {
      if (DIAGNOSTICS) {
         copies++;
      }

      if (this.used == this.limit) {
         return source.copy();
      }

      int slot = this.used++;
      if (slot == this.snapshots.size()) {
         this.snapshots.add(source.copy());
      } else {
         this.snapshots.get(slot).set(source);
         if (DIAGNOSTICS) {
            reuses++;
         }
      }

      return this.snapshots.get(slot);
   }

   public void prepared() {
      if (DIAGNOSTICS) {
         completions++;
      }

      this.used = 0;
   }

   public int retained() {
      return this.snapshots.size();
   }
}
