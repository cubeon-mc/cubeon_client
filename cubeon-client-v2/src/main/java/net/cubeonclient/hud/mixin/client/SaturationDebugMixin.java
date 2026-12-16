package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.render.RenderManager;
import net.cubeonclient.hud.render.SaturationOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
public abstract class SaturationDebugMixin {
   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void cubeonclient$debug(GuiGraphicsExtractor graphics, CallbackInfo ci) {
      if (RenderManager.debugScreenOpen()) {
         SaturationOverlay.debug(graphics);
      }
   }
}
