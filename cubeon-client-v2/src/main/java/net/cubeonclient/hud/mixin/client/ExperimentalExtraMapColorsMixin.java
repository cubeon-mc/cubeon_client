package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.resources.MapTextureManager$MapInstance")
public abstract class ExperimentalExtraMapColorsMixin {
   @Unique
   private final int[] cubeonclient$palette = new int[256];
   @Unique
   private final boolean[] cubeonclient$knownColors = new boolean[256];
   @Unique
   private long cubeonclient$paletteEpoch = -1L;

   @WrapOperation(
      method = "updateTextureIfNeeded",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/MapColor;getColorFromPackedId(I)I")
   )
   private int cubeonclient$color(int packed, Operation<Integer> original) {
      if (!RenderSystem.isOnRenderThread()) {
         return (Integer)original.call(new Object[]{packed});
      }

      long epoch = FastPulseTextWidths.generation();
      if (epoch != this.cubeonclient$paletteEpoch) {
         Arrays.fill(this.cubeonclient$knownColors, false);
         this.cubeonclient$paletteEpoch = epoch;
      }

      int index = packed & 0xFF;
      if (!this.cubeonclient$knownColors[index]) {
         this.cubeonclient$palette[index] = (Integer)original.call(new Object[]{packed});
         this.cubeonclient$knownColors[index] = true;
      }

      return this.cubeonclient$palette[index];
   }
}
