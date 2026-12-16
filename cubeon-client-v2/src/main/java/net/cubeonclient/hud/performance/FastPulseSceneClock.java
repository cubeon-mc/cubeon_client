package net.cubeonclient.hud.performance;

import java.util.concurrent.atomic.AtomicLong;

public final class FastPulseSceneClock {
   private static long frame;
   private static final AtomicLong TEXTURES = new AtomicLong();

   private FastPulseSceneClock() {
   }

   public static long frame() {
      return frame;
   }

   public static void nextFrame() {
      frame++;
   }

   public static long textures() {
      return TEXTURES.get();
   }

   public static void textureUpdate() {
      TEXTURES.incrementAndGet();
   }
}
