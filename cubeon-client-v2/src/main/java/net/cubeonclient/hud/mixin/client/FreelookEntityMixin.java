package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.modules.impl.render.FreelookModule;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class FreelookEntityMixin {
   @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubeonclient$freelookTurn(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      if (FreelookModule.consumeLook(this, cursorDeltaX, cursorDeltaY)) {
         ci.cancel();
      }
   }
}
