package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public class ScreenBackdropMixin {
   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubeonclient$escapeShutsMenuFirst(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      Object self = this;
      if (self instanceof TitleScreen || self instanceof PauseScreen) {
         if (event.isEscape() && LauncherRenderer.dismiss()) {
            cir.setReturnValue(true);
         }
      }
   }
}
