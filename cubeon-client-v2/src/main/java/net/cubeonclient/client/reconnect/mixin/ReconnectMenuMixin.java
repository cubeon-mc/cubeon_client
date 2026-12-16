package net.cubeonclient.client.reconnect.mixin;

import net.cubeonclient.client.reconnect.ReconnectTarget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.realms.RealmsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ReconnectMenuMixin {
   @Inject(method = {"init(II)V", "init(Lnet/minecraft/client/Minecraft;II)V"}, at = @At("HEAD"))
   private void cubeonclient$forgetServer(CallbackInfo unusedCi) {
      Object screen = this;
      if (screen instanceof TitleScreen || screen instanceof JoinMultiplayerScreen || screen instanceof SelectWorldScreen || screen instanceof RealmsScreen) {
         ReconnectTarget.clear();
      }
   }
}
