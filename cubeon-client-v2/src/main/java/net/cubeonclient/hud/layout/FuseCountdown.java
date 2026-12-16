package net.cubeonclient.hud.layout;

public final class FuseCountdown {
   private FuseCountdown() {
   }

   public static int hundredths(int fuse, float partialTick) {
      return fuse < 0 ? -1 : (int)Math.ceil(Math.max(0.0F, fuse - Math.max(0.0F, Math.min(1.0F, partialTick))) * 5.0F - 0.001F);
   }
}
