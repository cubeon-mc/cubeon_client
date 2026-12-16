package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BakedSheetGlyph.class)
public interface FastPulseSheetGlyphAccessor {
   @Accessor("textureView")
   GpuTextureView cubeonclient$texture();

   @Accessor("u0")
   float cubeonclient$u0();

   @Accessor("v0")
   float cubeonclient$v0();
}
