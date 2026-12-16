package net.cubeonclient.hud.performance;

public final class FastPulseSnapshot<T> {
   private final long lifetime;
   private Object world;
   private Object clientChunk;
   private Object serverChunk;
   private long generation;
   private long writtenAt;
   private T value;

   public FastPulseSnapshot(long lifetime) {
      if (lifetime <= 0L) {
         throw new IllegalArgumentException("Snapshot lifetime must be positive");
      }

      this.lifetime = lifetime;
   }

   public T get(Object world, Object clientChunk, Object serverChunk, long generation, long now) {
      long elapsed = now - this.writtenAt;
      return this.world == world
            && this.clientChunk == clientChunk
            && this.serverChunk == serverChunk
            && this.generation == generation
            && elapsed >= 0L
            && elapsed < this.lifetime
         ? this.value
         : null;
   }

   public void put(Object world, Object clientChunk, Object serverChunk, long generation, long now, T value) {
      this.world = world;
      this.clientChunk = clientChunk;
      this.serverChunk = serverChunk;
      this.generation = generation;
      this.writtenAt = now;
      this.value = value;
   }

   public void clear() {
      this.world = null;
      this.clientChunk = null;
      this.serverChunk = null;
      this.value = null;
   }
}
