package net.cubeonclient.hud.performance;

import java.util.Arrays;
import java.util.Objects;

public final class FastPulseBoundedCache<K, V> {
   private final FastPulseBoundedCache.Entry<K, V>[] entries;
   private final boolean identity;
   private Object context;
   private long generation;

   public FastPulseBoundedCache(int capacity, boolean identity) {
      if (capacity > 0 && (capacity & capacity - 1) == 0) {
         this.entries = new FastPulseBoundedCache.Entry[capacity];
         this.identity = identity;
      } else {
         throw new IllegalArgumentException("Capacity must be a positive power of two");
      }
   }

   public V get(K key, Object context, long generation) {
      this.select(context, generation);
      FastPulseBoundedCache.Entry<K, V> entry = this.entries[this.slot(key)];
      return entry == null || (this.identity ? entry.key != key : !Objects.equals(entry.key, key)) ? null : entry.value;
   }

   public void put(K key, Object context, long generation, V value) {
      this.select(context, generation);
      this.entries[this.slot(key)] = new FastPulseBoundedCache.Entry<>(key, value);
   }

   private void select(Object nextContext, long nextGeneration) {
      if (this.context != nextContext || this.generation != nextGeneration) {
         Arrays.fill(this.entries, null);
         this.context = nextContext;
         this.generation = nextGeneration;
      }
   }

   private int slot(K key) {
      int hash = this.identity ? System.identityHashCode(key) : Objects.hashCode(key);
      return (hash ^ hash >>> 16) & this.entries.length - 1;
   }

   private record Entry<K, V>(K key, V value) {
   }
}
