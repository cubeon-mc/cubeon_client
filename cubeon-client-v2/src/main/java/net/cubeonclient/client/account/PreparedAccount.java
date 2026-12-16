package net.cubeonclient.client.account;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.realmsclient.client.RealmsClient;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;

public final class PreparedAccount {
   private final User user;
   private final UserApiService api;
   private final Object profile;
   private final PlayerSocialManager social;
   private final RealmsClient realms;
   private final Runnable beforeCommit;
   private Runnable discard = () -> {};

   public PreparedAccount(User user, UserApiService api, Object profile, PlayerSocialManager social, RealmsClient realms, Runnable beforeCommit) {
      if (profile == null) {
         throw new IllegalStateException("Selected Minecraft profile is unavailable");
      }

      this.user = user;
      this.api = api;
      this.profile = profile;
      this.social = social;
      this.realms = realms;
      this.beforeCommit = beforeCommit;
   }

   public User user() {
      return this.user;
   }

   public UserApiService api() {
      return this.api;
   }

   public Object profile() {
      return this.profile;
   }

   public PlayerSocialManager social() {
      return this.social;
   }

   public RealmsClient realms() {
      return this.realms;
   }

   public Runnable beforeCommit() {
      return this.beforeCommit;
   }

   public PreparedAccount onDiscard(Runnable action) {
      this.discard = action;
      return this;
   }

   public void discard() {
      this.discard.run();
   }
}
