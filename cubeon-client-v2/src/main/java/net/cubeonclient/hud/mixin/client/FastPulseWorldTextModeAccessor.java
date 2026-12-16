package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.gui.Font.DisplayMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.feature.TextFeatureRenderer$GlyphRenderer")
public interface FastPulseWorldTextModeAccessor {
   @Accessor("displayMode")
   DisplayMode cubeonclient$displayMode();
}
