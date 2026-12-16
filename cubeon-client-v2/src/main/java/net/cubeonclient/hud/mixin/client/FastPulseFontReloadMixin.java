package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.FastPulseFontPixels;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FontManager.class)
public class FastPulseFontReloadMixin {
   @Inject(method = {"apply", "close"}, at = @At("HEAD"))
   private void cubeonclient$discardFontPixels(CallbackInfo ci) {
      FastPulseFontPixels.reset();
   }

   @Inject(method = {"apply", "updateOptions", "close"}, at = @At("HEAD"))
   private void cubeonclient$beforeFontChange(CallbackInfo ci) {
      FastPulseTextWidths.invalidateFonts();
   }

   @Inject(method = {"apply", "updateOptions", "close"}, at = @At("RETURN"))
   private void cubeonclient$afterFontChange(CallbackInfo ci) {
      FastPulseTextWidths.invalidateFonts();
   }
}
