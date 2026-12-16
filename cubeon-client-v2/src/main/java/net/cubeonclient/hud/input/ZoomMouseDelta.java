package net.cubeonclient.hud.input;

public final class ZoomMouseDelta {
   private double remainder;

   public int scale(int delta, double factor) {
      if (factor == 1.0) {
         this.remainder = 0.0;
         return delta;
      } else {
         double scaled = delta * factor + this.remainder;
         int whole = (int)scaled;
         this.remainder = scaled - whole;
         return whole;
      }
   }

   public void reset() {
      this.remainder = 0.0;
   }
}
