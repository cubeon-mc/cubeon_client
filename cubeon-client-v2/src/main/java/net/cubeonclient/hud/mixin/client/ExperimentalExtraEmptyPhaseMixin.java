package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SimpleFeatureRenderPhase.class)
public abstract class ExperimentalExtraEmptyPhaseMixin {
   @Unique
   private volatile boolean cubeonclient$possiblyPopulated;

   @Inject(method = "submit", at = @At("HEAD"))
   private void cubeonclient$markPopulated(CallbackInfo ci) {
      this.cubeonclient$possiblyPopulated = true;
   }

   @Inject(method = "clear", at = @At("RETURN"))
   private void cubeonclient$markEmpty(CallbackInfo ci) {
      this.cubeonclient$possiblyPopulated = false;
   }

   @Inject(method = "isEmpty", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$knownEmpty(CallbackInfoReturnable<Boolean> cir) {
      if (!this.cubeonclient$possiblyPopulated && RenderSystem.isOnRenderThread() && this.getClass().equals(SimpleFeatureRenderPhase.class)) {
         cir.setReturnValue(true);
      }
   }
}
