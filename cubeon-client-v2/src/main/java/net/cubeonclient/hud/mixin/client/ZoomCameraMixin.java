package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class ZoomCameraMixin {
   @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
   private void zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
      ModuleManager manager = ModuleManager.getInstance();
      ZoomModule module = manager == null ? null : manager.getModule(ZoomModule.class);
      float original = cir.getReturnValueF();
      float result = module == null ? original : (float)module.applyZoom(original);
      if (result != original) {
         cir.setReturnValue(result);
      }
   }
}
