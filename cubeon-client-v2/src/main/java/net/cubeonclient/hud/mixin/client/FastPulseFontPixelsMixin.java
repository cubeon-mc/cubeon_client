package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import net.cubeonclient.hud.performance.FastPulseFontPixels;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FontTexture.class)
public class FastPulseFontPixelsMixin {
   @Inject(method = "add", at = @At("RETURN"))
   private void cubeonclient$capturePixels(GlyphInfo info, GlyphBitmap bitmap, CallbackInfoReturnable<BakedSheetGlyph> ci) {
      FastPulseFontPixels.capture(bitmap, (BakedSheetGlyph)ci.getReturnValue());
   }
}
