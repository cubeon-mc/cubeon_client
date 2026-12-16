package net.cubeonclient.client.account;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import net.cubeonclient.client.account.mixin.RealmsClientAccessor;
import net.cubeonclient.client.account.mixin.SplashUserAccessor;
import net.cubeonclient.core.account.LauncherAccounts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import java.util.Optional;
import java.util.UUID;

public final class VersionAccountServices {
    public static void showScreen(Minecraft client, Screen screen) { client.setScreen(screen); }
    public static Screen currentScreen(Minecraft client) { return client.screen; }
    public static void clearChat(Minecraft client) { client.gui.getChat().clearMessages(true); }

    public static PreparedAccount prepare(Minecraft client, LauncherAccounts.Grant grant) throws Exception {
        boolean offline = "OFFLINE".equals(grant.accountType);
        User user = new User(grant.username, UUID.fromString(grant.uuid), grant.accessToken, Optional.empty(), Optional.empty());
        var auth = new YggdrasilAuthenticationService(client.getProxy());
        var api = offline ? UserApiService.OFFLINE : auth.createUserApiService(grant.accessToken);
        var profile = offline ? new ProfileResult(new GameProfile(user.getProfileId(), user.getName()))
                : auth.createMinecraftSessionService().fetchProfile(user.getProfileId(), true);
        var social = new PlayerSocialManager(client, api);
        var realms = RealmsClientAccessor.cubeonclient$create(user.getSessionId(), user.getName(), client);
        return new PreparedAccount(user, api, profile, social, realms, () -> {
            client.getChatListener().flushQueue();
            ((SplashUserAccessor)client.getSplashManager()).cubeonclient$setUser(user);
            RealmsClientAccessor.cubeonclient$setInstance(realms);
        });
    }
}
