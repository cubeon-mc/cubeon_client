package net.cubeonclient.hud.performance;

public final class FastPulseAnimationStamps {
   private final FastPulseBoundedCache<Object, Long> stamps = new FastPulseBoundedCache<>(256, true);

   public boolean current(Object key, long textures) {
      Long stamp = this.stamps.get(key, null, 0L);
      return stamp != null && stamp == textures;
   }

   public void baked(Object key, long textures) {
      this.stamps.put(key, null, 0L, textures);
   }
}
