package net.cubeonclient.hud.performance;

import java.util.function.Supplier;

public final class FastPulseFrameShapes<T> {
   private final Object[] worlds;
   private final Object[] states;
   private final Object[] shapes;
   private final long[] positions;
   private final boolean[] occupied;
   private final int[] touched;
   private int touchedCount;

   public FastPulseFrameShapes(int capacity) {
      if (capacity > 0 && (capacity & capacity - 1) == 0) {
         this.worlds = new Object[capacity];
         this.states = new Object[capacity];
         this.shapes = new Object[capacity];
         this.positions = new long[capacity];
         this.occupied = new boolean[capacity];
         this.touched = new int[capacity];
      } else {
         throw new IllegalArgumentException("capacity");
      }
   }

   public void clear() {
      for (int i = 0; i < this.touchedCount; i++) {
         int slot = this.touched[i];
         this.worlds[slot] = null;
         this.states[slot] = null;
         this.shapes[slot] = null;
         this.occupied[slot] = false;
      }

      this.touchedCount = 0;
   }

   public T get(Object world, Object state, long position, Supplier<T> original) {
      long hash = position ^ position >>> 33;
      hash *= -49064778989728563L;
      hash ^= hash >>> 33;
      int slot = ((int)hash ^ System.identityHashCode(state)) & this.shapes.length - 1;
      if (this.occupied[slot] && this.worlds[slot] == world && this.states[slot] == state && this.positions[slot] == position) {
         return (T)this.shapes[slot];
      }

      T shape = original.get();
      if (!this.occupied[slot]) {
         this.touched[this.touchedCount++] = slot;
      }

      this.worlds[slot] = world;
      this.states[slot] = state;
      this.positions[slot] = position;
      this.shapes[slot] = shape;
      this.occupied[slot] = true;
      return shape;
   }
}
