package net.cubeonclient.hud.boot;

public final class LoadingFade {
   static final long HOLD_MS = 300L;
   static final long FADE_MS = 500L;

   public static long told(long now, long fadeOutStart) {
      if (fadeOutStart == -1L) {
         return now;
      }

      long real = now - fadeOutStart;
      if (real <= 0L) {
         return now;
      }

      long told = real < 300L ? real * 1000L / 300L : 1000L + (real - 300L) * 1000L / 500L;
      return fadeOutStart + told;
   }

   private LoadingFade() {
   }
}
