package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.FastPulseSceneClock;
import net.cubeonclient.hud.performance.FastPulseShadowShapes;
import net.cubeonclient.hud.performance.FastPulseTextBaking;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class FastPulseSceneFrameMixin {
   @Inject(method = "runTick", at = @At("HEAD"))
   private void cubeonclient$nextFrame(CallbackInfo ci) {
      FastPulseSceneClock.nextFrame();
      FastPulseShadowShapes.beginFrame();
      FastPulseTextBaking.beginFrame();
   }
}
