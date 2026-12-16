package net.cubeonclient.hud.servers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class Leave {
   private Leave() {
   }

   public static void world(Minecraft client) {
      boolean local = client.isLocalServer();
      if (client.level != null) {
         client.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
      }

      if (local) {
         client.disconnectWithSavingScreen();
      } else {
         client.disconnectWithProgressScreen();
      }
   }
}
