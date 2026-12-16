package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.shulker.ShulkerFocus;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class ShulkerFrameMixin {
   @Inject(method = "runTick(Z)V", at = @At("TAIL"), require = 0)
   private void cubeonclient$shulkerFrameEnd(boolean tick, CallbackInfo info) {
      ShulkerFocus.frame();
   }
}
