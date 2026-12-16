package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.shulker.ShulkerFocus;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class ShulkerMouseMixin {
   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubeonclient$shulkerScroll(long window, double horizontal, double vertical, CallbackInfo info) {
      if (ShulkerFocus.scroll(vertical)) {
         info.cancel();
      }
   }
}
