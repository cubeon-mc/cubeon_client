package net.cubeonclient.hud.network;

import com.cubeon.client.BadgeNames;
import com.cubeon.client.Bridge;
import com.cubeon.client.skins.RemoteSkins;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public final class CubeOnUserCache {
   private static final CubeOnUserCache INSTANCE = new CubeOnUserCache();
   private Set<String> names = Set.of();
   private long rosterRevision = -1;
   private long playersRevision = -1;

   private CubeOnUserCache() {
   }

   public static CubeOnUserCache getInstance() {
      return INSTANCE;
   }

   public boolean isCubeOnClientUser(UUID uuid, String username) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.player.getUUID().equals(uuid)) return true;
      if (username == null || username.isEmpty()) return false;

      Bridge bridge = Bridge.get();
      long roster = bridge.revision();
      long players = bridge.playersRevision();
      if (roster != this.rosterRevision || players != this.playersRevision) {
         this.names = BadgeNames.from(bridge.snapshot(), bridge.players());
         this.rosterRevision = roster;
         this.playersRevision = players;
      }

      if (this.names.contains(username)) return true;
      RemoteSkins.context(client.level);
      return RemoteSkins.isCubeonPlayer(username);
   }
}
