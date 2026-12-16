package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.cubeonclient.hud.modules.impl.render.FreelookModule;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class FreelookCameraMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Shadow
   public abstract Entity entity();

   @Inject(method = "update", at = @At("HEAD"), require = 0)
   private void cubeonclient$freelookFrame(CallbackInfo ci) {
      FreelookModule.frameUpdate();
   }

   @Inject(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), require = 0)
   private void cubeonclient$freelookAim(CallbackInfo ci, @Local(argsOnly = true) float tickDelta) {
      float[] angles = FreelookModule.cameraAngles(this.entity(), tickDelta);
      if (angles != null) {
         this.setRotation(angles[0], angles[1]);
      }
   }

   @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), require = 0)
   private float cubeonclient$freelookDistance(float distance) {
      return distance * FreelookModule.distanceFactor();
   }
}
