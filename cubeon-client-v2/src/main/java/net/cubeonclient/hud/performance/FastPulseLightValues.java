package net.cubeonclient.hud.performance;

import java.util.Arrays;

public final class FastPulseLightValues {
   private final long[] positions = new long[1024];
   private final int[] values = new int[1024];
   private final int[] stamps = new int[1024];
   private Object snapshot;
   private int stamp = 1;

   public int get(Object snapshot, long position) {
      this.select(snapshot);
      int slot = slot(position);
      return this.stamps[slot] == this.stamp && this.positions[slot] == position ? this.values[slot] : -1;
   }

   public void put(Object snapshot, long position, int value) {
      this.select(snapshot);
      if (value >= 0 && value <= 15) {
         int slot = slot(position);
         this.positions[slot] = position;
         this.values[slot] = value;
         this.stamps[slot] = this.stamp;
      }
   }

   private void select(Object next) {
      if (this.snapshot != next) {
         this.snapshot = next;
         if (++this.stamp == 0) {
            Arrays.fill(this.stamps, 0);
            this.stamp = 1;
         }
      }
   }

   private static int slot(long position) {
      long mixed = position ^ position >>> 33;
      mixed *= -49064778989728563L;
      return (int)(mixed ^ mixed >>> 33) & 1023;
   }
}
