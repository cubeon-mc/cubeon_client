package net.cubeonclient.hud.performance;

import java.util.Arrays;
import java.util.HashMap;

public final class FastPulseGeometryCache<K, V> {
   private final Object[] keys;
   private final HashMap<K, V> entries;
   private Object context;
   private long generation;
   private int replacement = 1831565813;

   public FastPulseGeometryCache(int capacity) {
      if (capacity <= 0) {
         throw new IllegalArgumentException("capacity");
      }

      this.keys = new Object[capacity];
      this.entries = new HashMap<>(capacity);
   }

   public V get(K key, Object nextContext, long nextGeneration) {
      this.select(nextContext, nextGeneration);
      return this.entries.get(key);
   }

   public void put(K key, Object nextContext, long nextGeneration, V value) {
      this.select(nextContext, nextGeneration);
      if (this.entries.containsKey(key)) {
         this.entries.put(key, value);
      } else {
         int slot = this.entries.size();
         if (slot == this.keys.length) {
            this.replacement = this.replacement ^ this.replacement << 13;
            this.replacement = this.replacement ^ this.replacement >>> 17;
            this.replacement = this.replacement ^ this.replacement << 5;
            slot = (this.replacement & 2147483647) % this.keys.length;
            this.entries.remove(this.keys[slot]);
         }

         this.keys[slot] = key;
         this.entries.put(key, value);
      }
   }

   private void select(Object nextContext, long nextGeneration) {
      if (this.context != nextContext || this.generation != nextGeneration) {
         this.entries.clear();
         Arrays.fill(this.keys, null);
         this.context = nextContext;
         this.generation = nextGeneration;
      }
   }
}
