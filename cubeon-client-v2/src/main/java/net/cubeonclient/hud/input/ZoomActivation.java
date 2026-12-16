package net.cubeonclient.hud.input;

public final class ZoomActivation {
   private boolean active;
   private boolean wasDown;

   public static boolean modifiersMatch(int actual, int required, int shiftMask) {
      return (actual & ~shiftMask) == (required & ~shiftMask) && (actual & required) == required;
   }

   public boolean update(boolean enabled, boolean assigned, boolean inGame, boolean hold, boolean down) {
      if (!enabled || !assigned || !inGame) {
         this.active = false;
      } else if (hold) {
         this.active = down;
      } else if (down && !this.wasDown) {
         this.active = !this.active;
      }

      this.wasDown = down;
      return this.active;
   }

   public void reset() {
      this.active = false;
      this.wasDown = false;
   }
}
