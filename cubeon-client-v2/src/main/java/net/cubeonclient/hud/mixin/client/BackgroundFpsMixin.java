package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.cubeonclient.hud.input.ClientPreferences;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class BackgroundFpsMixin {
   @Inject(method = "getFramerateLimit()I", at = @At("RETURN"), cancellable = true)
   private void cubeonclient$backgroundLimit(CallbackInfoReturnable<Integer> cir) {
      cir.setReturnValue(ClientPreferences.backgroundLimit((Integer)cir.getReturnValue(), Minecraft.getInstance().isWindowActive()));
   }
}
