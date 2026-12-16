package net.cubeonclient.hud.performance;

public final class FastPulseSamples {
   private final int[] samples;
   private int count;
   private int cursor;
   private long sum;

   public FastPulseSamples(int capacity) {
      if (capacity < 1) {
         throw new IllegalArgumentException("Sample capacity must be positive");
      }

      this.samples = new int[capacity];
   }

   public void add(int sample) {
      if (this.count == this.samples.length) {
         this.sum = this.sum - this.samples[this.cursor];
      } else {
         this.count++;
      }

      this.samples[this.cursor] = sample;
      this.sum += sample;
      this.cursor = (this.cursor + 1) % this.samples.length;
   }

   public int average() {
      return this.count == 0 ? 0 : (int)(this.sum / this.count);
   }

   public void clear() {
      this.count = 0;
      this.cursor = 0;
      this.sum = 0L;
   }
}
