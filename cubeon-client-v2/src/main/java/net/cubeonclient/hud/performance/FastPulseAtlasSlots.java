package net.cubeonclient.hud.performance;

import java.util.IdentityHashMap;

public final class FastPulseAtlasSlots<K> {
   private final int capacity;
   private final IdentityHashMap<K, Integer> slots = new IdentityHashMap<>();
   private long generation = Long.MIN_VALUE;
   private int scale;
   private int next;

   public FastPulseAtlasSlots(int capacity) {
      if (capacity <= 0) {
         throw new IllegalArgumentException("capacity");
      }

      this.capacity = capacity;
   }

   public boolean select(long nextGeneration, int nextScale) {
      if (this.generation == nextGeneration && this.scale == nextScale) {
         return false;
      }

      this.clear();
      this.generation = nextGeneration;
      this.scale = nextScale;
      return true;
   }

   public int get(K key) {
      return this.slots.getOrDefault(key, -1);
   }

   public int reserve() {
      return this.next < this.capacity ? this.next++ : -1;
   }

   public void publish(K key, int slot) {
      if (key != null && slot >= 0 && slot < this.next && !this.slots.containsValue(slot)) {
         this.slots.put(key, slot);
      } else {
         throw new IllegalArgumentException("Unreserved or occupied slot");
      }
   }

   public void clear() {
      this.slots.clear();
      this.next = 0;
   }
}
