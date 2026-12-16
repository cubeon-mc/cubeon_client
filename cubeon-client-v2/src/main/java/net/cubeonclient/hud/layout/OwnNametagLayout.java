package net.cubeonclient.hud.layout;

public final class OwnNametagLayout {
   private OwnNametagLayout() {
   }

   public static float scale(int textWidth, int viewportWidth) {
      return Math.min(0.75F, Math.max(0.0F, viewportWidth - 4.0F) / Math.max(1.0F, textWidth + 4.0F));
   }
}
