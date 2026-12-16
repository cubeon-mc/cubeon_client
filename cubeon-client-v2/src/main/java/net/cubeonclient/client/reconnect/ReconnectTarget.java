package net.cubeonclient.client.reconnect;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public record ReconnectTarget(ServerAddress address, ServerData data) {
   private static ReconnectTarget current;

   public static ReconnectTarget current() {
      return current;
   }

   public static void remember(ServerAddress address, ServerData data) {
      current = data != null && !data.isRealm() && address != null && !address.getHost().isBlank() ? new ReconnectTarget(address, data) : null;
   }

   public static void clear() {
      current = null;
   }
}
