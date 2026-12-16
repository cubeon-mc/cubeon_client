package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.modules.impl.render.TimeChanger;
import net.minecraft.client.ClientClockManager.ClientClockInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockInstance.class)
public class ClientLevelDataMixin {
   @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true, require = 0)
   private void cubeonclient$shownTime(CallbackInfoReturnable<Long> cir) {
      if (TimeChanger.overrides()) {
         cir.setReturnValue(TimeChanger.shownTime((Long)cir.getReturnValue()));
      }
   }

   @Inject(method = "partialTick", at = @At("RETURN"), cancellable = true, require = 0)
   private void cubeonclient$stillTime(CallbackInfoReturnable<Float> cir) {
      if (TimeChanger.overrides()) {
         cir.setReturnValue(0.0F);
      }
   }
}
