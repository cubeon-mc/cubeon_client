package net.cubeonclient.model;

public final class CosmeticFlags {
   public static final int SHOW_WITH_HELMET = 1;
   public static final int LOCK_ORIENTATION = 2;
   public static final int DONT_MIRROR = 4;
   public static final int SHOW_WITH_CAPE = 8;
   private static final int FRAME_DELAY_SHIFT = 4;
   private static final int FRAME_DELAY_MASK = 31;
   private static final int FRAME_DELAY_STEP_MS = 50;

   public static int frameDelayMs(int flags) {
      return 50 * (flags >> 4 & 31);
   }

   public static int withFrameDelayMs(int flags, int delayMs) {
      int steps = Math.max(0, Math.min(31, delayMs / 50));
      return flags & -497 | steps << 4;
   }

   private CosmeticFlags() {
   }
}
