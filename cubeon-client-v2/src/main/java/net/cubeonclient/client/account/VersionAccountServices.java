package net.cubeonclient.client.account;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.FriendsService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import com.mojang.authlib.services.ProfileResult;
import com.mojang.realmsclient.client.RealmsClient;
import java.util.Optional;
import java.util.UUID;
import net.cubeonclient.client.account.mixin.FriendUpdateAccessor;
import net.cubeonclient.client.account.mixin.RealmsClientAccessor;
import net.cubeonclient.client.account.mixin.SplashUserAccessor;
import net.cubeonclient.core.account.LauncherAccounts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;

public final class VersionAccountServices {
   public static void showScreen(Minecraft client, Screen screen) {
      client.gui.setScreen(screen);
   }

   public static Screen currentScreen(Minecraft client) {
      return client.gui.screen();
   }

   public static void clearChat(Minecraft client) {
      client.gui.hud.getChat().clearMessages(true);
   }

   public static PreparedAccount prepare(Minecraft client, LauncherAccounts.Grant grant) throws Exception {
      boolean offline = "OFFLINE".equals(grant.accountType);
      User user = new User(grant.username, UUID.fromString(grant.uuid), grant.accessToken, Optional.empty(), Optional.empty());
      MinecraftServicesDiscoveryService discovery = MinecraftServicesDiscoveryService.create(client.getProxy());
      UserApiService api = offline ? UserApiService.OFFLINE : discovery.createUserApiService(grant.accessToken);
      ProfileResult profile = offline
         ? new ProfileResult(new GameProfile(user.getProfileId(), user.getName()))
         : discovery.createMinecraftSessionService().fetchProfile(user.getProfileId(), true);
      FriendsService friends = discovery.createFriendsService(grant.accessToken);
      RemoteFriendListUpdateHandler updates = new RemoteFriendListUpdateHandler(friends, client);
      PlayerSocialManager social = new PlayerSocialManager(client, api, friends, updates);
      RealmsClient realms = RealmsClientAccessor.cubeonclient$create(user.getSessionId(), user.getName(), client);
      return new PreparedAccount(user, api, profile, social, realms, () -> {
         client.gui.chatListener().flushQueue();
         ((SplashUserAccessor)client.gui.splashManager()).cubeonclient$setUser(user);
         FriendUpdateAccessor accessor = (FriendUpdateAccessor)client;
         accessor.cubeonclient$getFriendUpdates().close();
         accessor.cubeonclient$setFriendUpdates(updates);
         RealmsClientAccessor.cubeonclient$setInstance(realms);
      }).onDiscard(updates::close);
   }
}
