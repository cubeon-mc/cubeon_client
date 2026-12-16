package net.cubeonclient.hud.render;

public final class BlurShutter {
   public static final float LONGEST_SECONDS = 0.25F;
   private static final int FRAMES = 512;
   private final long[] nanos = new long[512];
   private final float[][] turns = new float[512][16];
   private final double[] xs = new double[512];
   private final double[] ys = new double[512];
   private final double[] zs = new double[512];
   private int newest;
   private int count;

   public static float seconds(float strength, boolean byRefreshRate, int refreshRate, float averageFrameSeconds) {
      float unit = averageFrameSeconds > 0.0F ? averageFrameSeconds : 0.016666668F;
      if (byRefreshRate && refreshRate > 0) {
         unit = 1.0F / refreshRate;
      }

      float reach = strength * unit;
      return reach > 0.0F ? Math.min(0.25F, reach) : 0.0F;
   }

   public void clear() {
      this.count = 0;
   }

   public void add(long frameNanos, float[] turn, double movedX, double movedY, double movedZ) {
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;
      if (this.count > 0) {
         x = this.xs[this.newest] + movedX;
         y = this.ys[this.newest] + movedY;
         z = this.zs[this.newest] + movedZ;
      }

      this.newest = (this.newest + 1) % 512;
      this.nanos[this.newest] = frameNanos;
      System.arraycopy(turn, 0, this.turns[this.newest], 0, 16);
      this.xs[this.newest] = x;
      this.ys[this.newest] = y;
      this.zs[this.newest] = z;
      if (this.count < 512) {
         this.count++;
      }
   }

   public void ago(float seconds, float[] turnOut, float[] movedOut) {
      if (this.count != 0) {
         long target = this.nanos[this.newest] - (long)(Math.max(0.0F, Math.min(0.25F, seconds)) * 1.0E9);
         int newer = this.newest;
         int older = this.newest;

         for (int kept = 1; kept < this.count && this.nanos[older] > target; kept++) {
            newer = older;
            older = (older + 512 - 1) % 512;
         }

         long span = this.nanos[newer] - this.nanos[older];
         float along = 0.0F;
         if (span > 0L && target > this.nanos[older]) {
            along = (float)((double)(target - this.nanos[older]) / span);
         }

         float[] from = this.turns[older];
         float[] to = this.turns[newer];

         for (int i = 0; i < 16; i++) {
            turnOut[i] = from[i] + (to[i] - from[i]) * along;
         }

         movedOut[0] = (float)(this.xs[this.newest] - (this.xs[older] + (this.xs[newer] - this.xs[older]) * along));
         movedOut[1] = (float)(this.ys[this.newest] - (this.ys[older] + (this.ys[newer] - this.ys[older]) * along));
         movedOut[2] = (float)(this.zs[this.newest] - (this.zs[older] + (this.zs[newer] - this.zs[older]) * along));
      }
   }
}
