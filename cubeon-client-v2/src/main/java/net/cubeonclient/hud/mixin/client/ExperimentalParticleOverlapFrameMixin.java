package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalParticleOverlap;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class ExperimentalParticleOverlapFrameMixin {
   @Inject(method = {"runTick", "tick", "close"}, at = @At("HEAD"))
   private void cubeonclient$finishParticleWork(CallbackInfo ci) {
      ExperimentalParticleOverlap.complete();
   }
}
