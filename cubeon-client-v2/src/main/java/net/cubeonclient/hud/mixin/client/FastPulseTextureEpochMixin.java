package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.FastPulseSceneClock;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public class FastPulseTextureEpochMixin {
   @Inject(method = {"cycleAnimationFrames", "upload", "clearTextureData"}, at = @At("HEAD"))
   private void cubeonclient$textureEpoch(CallbackInfo ci) {
      FastPulseSceneClock.textureUpdate();
   }
}
