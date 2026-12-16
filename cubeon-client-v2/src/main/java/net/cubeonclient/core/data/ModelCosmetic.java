package net.cubeonclient.core.data;

public record ModelCosmetic(String id, String modelJson, byte[] texture, Attach attach, int flags) {
   public static final class Flags {
      public static final int SHOW_WITH_HELMET = 1;
      public static final int LOCK_ORIENTATION = 2;
      public static final int DONT_MIRROR = 4;
      public static final int SHOW_WITH_CAPE = 8;
      public static final int PLAYER_SPACE = 512;

      private Flags() {
      }

      public static int frameDelayMs(int flags) {
         return 50 * (flags >> 4 & 31);
      }

      public static boolean playerSpace(int flags) {
         return (flags & 512) != 0;
      }
   }
}
