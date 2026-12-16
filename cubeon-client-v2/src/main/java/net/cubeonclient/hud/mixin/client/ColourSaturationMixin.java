package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.cubeonclient.hud.render.ColourSaturationPass;
import net.cubeonclient.hud.render.LiveView;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class ColourSaturationMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   @Inject(
      method = "render()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;blitEntityOutline()V", shift = Shift.AFTER),
      require = 0
   )
   private void cubeonclient$colourSaturation(CallbackInfo ci) {
      ColourSaturationPass.apply(this.resourcePool);
      LiveView.capture();

      try {
         SmallItemsModule.keepPopMoving();
      } catch (RuntimeException var3) {
      }
   }
}
