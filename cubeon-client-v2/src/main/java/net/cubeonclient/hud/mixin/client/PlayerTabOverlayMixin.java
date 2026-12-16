package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import net.cubeonclient.hud.network.CubeOnUserCache;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
   @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
   private Component onGetNameForDisplay(Component original, PlayerInfo playerInfo) {
      if (original == null || !NametagIconModule.shouldShowInTabList()) {
         return original;
      }

      var profile = playerInfo.getProfile();
      return CubeOnUserCache.getInstance().isCubeOnClientUser(profile.id(), profile.name())
         ? NametagIconModule.withIcon(original)
         : original;
   }
}
