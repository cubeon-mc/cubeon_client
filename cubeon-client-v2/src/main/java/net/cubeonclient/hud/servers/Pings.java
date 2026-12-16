package net.cubeonclient.hud.servers;

import java.net.UnknownHostException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.server.network.EventLoopGroupHolder;

public final class Pings {
   private Pings() {
   }

   public static void add(ServerStatusPinger pinger, Minecraft client, ServerData server, Runnable onSave, Runnable onDone) throws UnknownHostException {
      pinger.pingServer(server, onSave, onDone, EventLoopGroupHolder.remote(client.options.useNativeTransport()));
   }
}
