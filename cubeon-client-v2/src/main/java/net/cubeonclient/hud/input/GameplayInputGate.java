package net.cubeonclient.hud.input;

import java.util.Arrays;

public final class GameplayInputGate {
   private final boolean[] blocked;

   public GameplayInputGate(int keyCount) {
      this.blocked = new boolean[keyCount];
   }

   public static boolean eligible(boolean inWorld, boolean screenOpen, boolean windowActive) {
      return inWorld && !screenOpen && windowActive;
   }

   public void suspend() {
      Arrays.fill(this.blocked, true);
   }

   public boolean keyDown(int key, boolean rawDown) {
      if (key > 0 && key < this.blocked.length) {
         if (!rawDown) {
            this.blocked[key] = false;
         }

         return rawDown && !this.blocked[key];
      } else {
         return false;
      }
   }
}
