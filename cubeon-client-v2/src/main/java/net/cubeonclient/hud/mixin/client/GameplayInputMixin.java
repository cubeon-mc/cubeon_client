package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GameplayInputMixin {
   @Inject(method = "setScreen", at = @At("HEAD"))
   private void screenChanged(Screen screen, CallbackInfo ci) {
      GameplayInput.suspend();
      LauncherRenderer.screenChanged();
   }
}
