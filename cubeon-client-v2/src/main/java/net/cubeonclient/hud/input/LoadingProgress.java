package net.cubeonclient.hud.input;

public final class LoadingProgress {
   private float displayed;
   private long previous;

   public float update(float actual, boolean done, long now) {
      float target = done ? 1.0F : Math.max(0.0F, Math.min(0.99F, actual));
      double seconds = this.previous == 0L ? 0.016666666666666666 : Math.max(0.0, (now - this.previous) / 1.0E9);
      this.previous = now;
      if (done) {
         this.displayed = 1.0F;
      } else {
         this.displayed = this.displayed + (target - this.displayed) * (float)(1.0 - Math.exp(-12.0 * seconds));
      }

      this.displayed = Math.max(0.0F, Math.min(target, this.displayed));
      return this.displayed;
   }
}
