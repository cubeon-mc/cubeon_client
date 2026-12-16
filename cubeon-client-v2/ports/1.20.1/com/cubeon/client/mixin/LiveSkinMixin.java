package com.cubeon.client.mixin;

import com.cubeon.client.cosmetics.CosmeticPlayers;
import com.cubeon.client.skins.CapeAnimation;
import com.cubeon.client.skins.CosmeticSkinTexture;
import com.cubeon.client.skins.LiveCape;
import com.cubeon.client.skins.LiveCapeTexture;
import com.cubeon.client.skins.LiveSkin;
import com.cubeon.client.skins.LiveSkinTexture;
import com.cubeon.client.skins.RemoteSkinTexture;
import com.cubeon.client.skins.RemoteSkins;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractClientPlayer.class, priority = 900)
public abstract class LiveSkinMixin {
   private boolean cubeon$local() {
      return (Object)this == Minecraft.getInstance().player;
   }

   private String cubeon$name() {
      return ((AbstractClientPlayer)(Object)this).getName().getString();
   }

   private UUID cubeon$account() {
      if (!this.cubeon$local()) {
         return null;
      }

      User session = Minecraft.getInstance().getUser();
      return LiveSkin.accountProfile(session.getAccessToken(), session.getProfileId());
   }

   private RemoteSkins.Skin cubeon$remote(UUID account) {
      Minecraft client = Minecraft.getInstance();
      RemoteSkins.context(client.level);
      return this.cubeon$local() ? RemoteSkins.getOfficial(account) : RemoteSkins.get(this.cubeon$name());
   }

   @Inject(method = "getSkinTextureLocation", at = @At("RETURN"), cancellable = true, require = 1)
   private void cubeon$skin(CallbackInfoReturnable<ResourceLocation> callback) {
      AbstractClientPlayer player = (AbstractClientPlayer)(Object)this;
      UUID account = this.cubeon$account();
      ResourceLocation texture = this.cubeon$local() && account == null
         ? LiveSkinTexture.texture()
         : RemoteSkinTexture.texture(account == null ? this.cubeon$name() : account.toString(), this.cubeon$remote(account));
      ResourceLocation source = texture == null ? (ResourceLocation)callback.getReturnValue() : texture;
      ResourceLocation body = CosmeticSkinTexture.texture(source, this, CosmeticPlayers.selection(player), "slim".equals(player.getModelName()));
      if (body != null && !body.equals(callback.getReturnValue())) {
         callback.setReturnValue(body);
      }
   }

   @Inject(method = "getModelName", at = @At("RETURN"), cancellable = true, require = 1)
   private void cubeon$model(CallbackInfoReturnable<String> callback) {
      UUID account = this.cubeon$account();
      if (this.cubeon$local() && account == null) {
         LiveSkin.Applied skin = LiveSkin.get();
         if (skin != null && LiveSkinTexture.texture() != null) {
            callback.setReturnValue(skin.slim() ? "slim" : "default");
         }
      } else {
         RemoteSkins.Skin remote = this.cubeon$remote(account);
         if (RemoteSkinTexture.texture(account == null ? this.cubeon$name() : account.toString(), remote) != null) {
            callback.setReturnValue(remote.slim() ? "slim" : "default");
         }
      }
   }

   @Inject(method = "getElytraTextureLocation", at = @At("RETURN"), cancellable = true, require = 1)
   private void cubeon$elytra(CallbackInfoReturnable<ResourceLocation> callback) {
      if (this.cubeon$local() && LiveCape.get() != null) {
         callback.setReturnValue(
            (ResourceLocation)LiveCape.elytra(
               LiveCape.get(), (ResourceLocation)callback.getReturnValue(), new ResourceLocation("minecraft", "textures/entity/elytra.png")
            )
         );
      }
   }

   @Inject(method = "getCloakTextureLocation", at = @At("RETURN"), cancellable = true, require = 1)
   private void cubeon$cape(CallbackInfoReturnable<ResourceLocation> callback) {
      CapeAnimation.Applied cape = LiveCape.get();
      if (this.cubeon$local()) {
         boolean visible = Minecraft.getInstance().options.isModelPartEnabled(PlayerModelPart.CAPE);
         if (!visible) {
            callback.setReturnValue(null);
         } else if (cape == null) {
            LiveCapeTexture.texture();
         } else {
            ResourceLocation texture = LiveCapeTexture.texture();
            if (cape.hidden()) {
               callback.setReturnValue(null);
            } else {
               if (texture != null) {
                  callback.setReturnValue(texture);
               }
            }
         }
      }
   }

   @Inject(method = "isCapeLoaded", at = @At("RETURN"), cancellable = true, require = 1)
   private void cubeon$capeVisible(CallbackInfoReturnable<Boolean> callback) {
      CapeAnimation.Applied cape = LiveCape.get();
      if (this.cubeon$local()) {
         if (!Minecraft.getInstance().options.isModelPartEnabled(PlayerModelPart.CAPE)) {
            callback.setReturnValue(false);
         } else if (cape == null) {
            LiveCapeTexture.texture();
         } else {
            ResourceLocation texture = LiveCapeTexture.texture();
            if (cape.hidden()) {
               callback.setReturnValue(false);
            } else if (texture != null) {
               callback.setReturnValue(true);
            }
         }
      }
   }
}
