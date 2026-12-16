package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.gui.HudStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
public class HudFadeMixin {
   @ModifyVariable(
      method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 2,
      require = 0
   )
   private int cubeonclient$fadeText(int color) {
      return HudStack.faded(color);
   }

   @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 4, require = 0)
   private int cubeonclient$fadeFill(int color) {
      return HudStack.fadedShape(color);
   }

   @ModifyVariable(
      method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;IIIIFFFFI)V",
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 4,
      require = 0
   )
   private int cubeonclient$fadeBlit(int color) {
      return HudStack.fadedShape(color);
   }
}
