package net.cubeonclient.hud.performance;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.util.profiling.Profiler;

public final class ExperimentalParticleOverlap {
   private ExperimentalParticleOverlap() {
   }

   public static CompletableFuture<Void> joinLater(CompletableFuture<?>[] tasks, Object engine) {
      return engine instanceof ExperimentalParticleOverlap.Owner owner && tasks.length > 0 && owner.cubeonclient$deferParticles(tasks)
         ? CompletableFuture.completedFuture(null)
         : CompletableFuture.allOf(tasks);
   }

   public static <T> Iterator<T> finishLater(List<T> tasks, Object engine) {
      if (engine instanceof ExperimentalParticleOverlap.Owner owner && owner.cubeonclient$particlesPending()) {
         for (int i = 0; i < tasks.size(); i++) {
            Profiler.get().pop();
         }

         return Collections.emptyIterator();
      } else {
         return tasks.iterator();
      }
   }

   public static void complete() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.particleEngine instanceof ExperimentalParticleOverlap.Owner owner) {
         owner.cubeonclient$completeParticles();
      }
   }

   public interface Owner {
      boolean cubeonclient$deferParticles(CompletableFuture<?>[] var1);

      boolean cubeonclient$particlesPending();

      void cubeonclient$completeParticles();
   }
}
