package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Font.class)
public class FastPulseFontMixin {
   @Unique
   private static final boolean cubeonclient$cacheWidths = !Boolean.getBoolean("cubeonclient.fastpulse.disableTextWidths")
      && !FabricLoader.getInstance().isModLoaded("tekst");
   @Unique
   private final FastPulseTextWidths cubeonclient$textWidths = new FastPulseTextWidths();

   @WrapMethod(method = "width(Ljava/lang/String;)I")
   private int cubeonclient$measureOnce(String text, Operation<Integer> original) {
      if (!cubeonclient$cacheWidths) {
         return (Integer)original.call(new Object[]{text});
      }

      long generation = FastPulseTextWidths.generation();
      int cached = this.cubeonclient$textWidths.get(text, generation);
      if (cached >= 0) {
         return cached;
      }

      int width = (Integer)original.call(new Object[]{text});
      this.cubeonclient$textWidths.put(text, width, generation);
      return width;
   }
}
