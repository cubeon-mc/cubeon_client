package net.cubeonclient.hud.discover;

import java.util.IdentityHashMap;
import java.util.Map;
import net.cubeonclient.core.discover.DiscoverFeed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

public final class DiscoverServerList extends ServerList {
   private final Map<ServerData, DiscoverFeed.Server> listed = new IdentityHashMap<>();

   public DiscoverServerList(Minecraft client) {
      super(client);
   }

   void fill(ServerData server, DiscoverFeed.Server entry) {
      super.add(server, false);
      this.listed.put(server, entry);
   }

   DiscoverFeed.Server listed(ServerData server) {
      return this.listed.get(server);
   }

   public void load() {
   }

   public void save() {
   }

   public void add(ServerData server, boolean hidden) {
   }

   public void remove(ServerData server) {
   }

   public void swap(int first, int second) {
   }

   public void replace(int index, ServerData server) {
   }

   public ServerData unhide(String ip) {
      return null;
   }
}
