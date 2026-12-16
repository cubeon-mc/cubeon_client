package net.cubeonclient.hud.performance;

import com.mojang.renderpearl.backend.vulkan.Destroyable;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.DestructionQueue.Destroyer;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer.Direct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ExperimentalVulkanDestroyer implements Destroyer<Destroyable> {
   private final Destroyer<Destroyable> original;
   private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "FastPulse Vulkan resource cleanup");
      thread.setDaemon(true);
      return thread;
   });
   private CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);
   private final List<Destroyable> batch = new ArrayList<>();
   private int queued;

   public ExperimentalVulkanDestroyer(Destroyer<Destroyable> original) {
      this.original = original;
   }

   public void begin(int count) {
      if (this.pending.isCompletedExceptionally()) {
         this.pending.join();
      }

      this.original.begin(count);
   }

   public void destroy(Destroyable resource) {
      Class<?> type = resource.getClass();
      if (type != Direct.class && type != VulkanGpuTexture.class && type != VulkanGpuTextureView.class) {
         this.drain();
         this.original.destroy(resource);
      } else {
         this.batch.add(resource);
         if (this.batch.size() >= 128) {
            this.flush();
         }
      }
   }

   public void end() {
      this.original.end();
      this.flush();
   }

   private void flush() {
      if (!this.batch.isEmpty()) {
         List<Destroyable> work = List.copyOf(this.batch);
         this.batch.clear();
         this.queued = this.queued + work.size();
         this.pending = this.pending.thenRunAsync(() -> work.forEach(this.original::destroy), this.worker);
         if (this.queued >= 4096) {
            this.pending.join();
            this.queued = 0;
         }
      }
   }

   private void drain() {
      this.flush();
      this.pending.join();
      this.queued = 0;
   }

   public void finish() {
      try {
         this.drain();
      } finally {
         this.worker.shutdown();
      }
   }
}
