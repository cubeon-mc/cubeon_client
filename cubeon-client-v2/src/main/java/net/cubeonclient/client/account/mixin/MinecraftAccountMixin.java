package net.cubeonclient.client.account.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.realmsclient.gui.RealmsDataFetcher;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import net.cubeonclient.client.account.AccountIdentity;
import net.cubeonclient.client.account.PreparedAccount;
import net.cubeonclient.client.account.PreparedIdentitySwitch;
import net.cubeonclient.client.account.SkinCacheReset;
import net.cubeonclient.client.account.VersionAccountServices;
import net.cubeonclient.core.account.LauncherAccounts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Minecraft.class)
public abstract class MinecraftAccountMixin implements AccountIdentity {
   @Shadow
   @Final
   @Mutable
   private User user;
   @Shadow
   @Final
   @Mutable
   private UserApiService userApiService;
   @Shadow
   @Final
   @Mutable
   private CompletableFuture<?> profileFuture;
   @Shadow
   @Final
   @Mutable
   private CompletableFuture<UserProperties> userPropertiesFuture;
   @Shadow
   @Final
   @Mutable
   private PlayerSocialManager playerSocialManager;
   @Shadow
   @Final
   @Mutable
   private ProfileKeyPairManager profileKeyPairManager;
   @Shadow
   @Final
   @Mutable
   private ClientTelemetryManager telemetryManager;
   @Shadow
   @Final
   @Mutable
   private RealmsDataFetcher realmsDataFetcher;
   @Shadow
   private ReportingContext reportingContext;
   @Shadow
   private Connection pendingConnection;

   @Override
   public boolean cubeonclient$isDisconnected() {
      Minecraft client = (Minecraft)(Object)this;
      return client.level == null
         && client.player == null
         && client.getConnection() == null
         && !client.hasSingleplayerServer()
         && this.pendingConnection == null;
   }

   @Override
   public AccountIdentity.Prepared cubeonclient$prepareIdentity(LauncherAccounts.Grant grant) throws Exception {
      Minecraft client = (Minecraft)(Object)this;
      PreparedAccount prepared = VersionAccountServices.prepare(client, grant);

      UserProperties properties;
      try {
         properties = prepared.api().fetchProperties();
      } catch (Exception unavailable) {
         prepared.discard();
         throw unavailable;
      }

      ProfileKeyPairManager keys = "OFFLINE".equals(grant.accountType)
         ? ProfileKeyPairManager.EMPTY_KEY_MANAGER
         : ProfileKeyPairManager.create(prepared.api(), prepared.user(), client.gameDirectory.toPath());
      ReportingContext reports = ReportingContext.create(ReportEnvironment.local(), prepared.api());
      Runnable commit = () -> {
         if (client.isSameThread() && this.cubeonclient$isDisconnected() && grant.expiresAt > Instant.now().getEpochSecond()) {
            ClientTelemetryManager telemetry = new ClientTelemetryManager(client, prepared.api(), prepared.user());
            RealmsDataFetcher realms = new RealmsDataFetcher(prepared.realms());
            prepared.beforeCommit().run();
            this.playerSocialManager.stopOnlineMode();
            this.telemetryManager.close();
            this.user = prepared.user();
            this.userApiService = prepared.api();
            this.profileFuture = CompletableFuture.completedFuture(prepared.profile());
            this.userPropertiesFuture = CompletableFuture.completedFuture(properties);
            this.playerSocialManager = prepared.social();
            this.profileKeyPairManager = keys;
            this.reportingContext = reports;
            this.telemetryManager = telemetry;
            this.realmsDataFetcher = realms;
            RealmsAvailabilityAccessor.cubeonclient$setFuture(null);
            ((SkinCacheReset)client.getSkinManager()).cubeonclient$clearAccountSkins();
            VersionAccountServices.clearChat(client);
            client.updateTitle();
         } else {
            throw new IllegalStateException("Account switching requires a disconnected client thread");
         }
      };
      return new PreparedIdentitySwitch(commit, prepared::discard);
   }
}
