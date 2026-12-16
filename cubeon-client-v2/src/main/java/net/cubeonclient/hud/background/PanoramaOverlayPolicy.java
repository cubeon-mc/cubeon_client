package net.cubeonclient.hud.background;

public final class PanoramaOverlayPolicy {
   private static boolean own;

   private PanoramaOverlayPolicy() {
   }

   public static boolean setOwn(boolean value) {
      boolean previous = own;
      own = value;
      return previous;
   }

   public static boolean drawPackOverlay() {
      return !own;
   }
}
