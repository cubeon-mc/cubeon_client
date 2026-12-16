package net.cubeonclient.hud.modules.impl.hud;

import java.util.function.Supplier;

public final class HudTextCache<T> {
   private final long beatNanos;
   private T value;
   private long builtAt;
   private boolean preview;

   public HudTextCache() {
      this(50L);
   }

   public HudTextCache(long beatMillis) {
      this.beatNanos = beatMillis * 1000000L;
   }

   public T get(boolean previewNow, Supplier<T> build) {
      long now = System.nanoTime();
      if (this.value == null || previewNow != this.preview || now - this.builtAt >= this.beatNanos) {
         this.value = build.get();
         this.preview = previewNow;
         this.builtAt = now;
      }

      return this.value;
   }

   public void clear() {
      this.value = null;
   }
}
