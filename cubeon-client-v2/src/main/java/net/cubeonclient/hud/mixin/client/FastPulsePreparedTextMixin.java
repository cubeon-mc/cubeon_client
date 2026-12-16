package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulseGlyphSequence;
import net.cubeonclient.hud.performance.FastPulsePreparedGeometry;
import net.cubeonclient.hud.performance.FastPulseRenderPolicy;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Font.class)
public class FastPulsePreparedTextMixin {
   @Unique
   private static final boolean cubeonclient$enabled = !Boolean.getBoolean("cubeonclient.fastpulse.disableTextGeometry")
      && !FabricLoader.getInstance().isModLoaded("tekst");
   @Unique
   private final FastPulsePreparedGeometry cubeonclient$prepared = new FastPulsePreparedGeometry();

   @Unique
   private boolean cubeonclient$eligible(float x, float y) {
      Minecraft client = Minecraft.getInstance();
      return cubeonclient$enabled && client != null && client.isSameThread() && Float.isFinite(x) && Float.isFinite(y) && this.getClass().equals(Font.class);
   }

   @WrapMethod(method = "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;")
   private PreparedText cubeonclient$prepareString(String text, float x, float y, int color, boolean shadow, int background, Operation<PreparedText> original) {
      if (this.cubeonclient$eligible(x, y) && FastPulseGlyphSequence.cacheable(text)) {
         int policy = FastPulseRenderPolicy.snapshot();
         if (policy < 0) {
            return (PreparedText)original.call(new Object[]{text, x, y, color, shadow, background});
         }

         Object key = List.of(policy, text, x, y, color, shadow, background);
         Object language = Language.getInstance();
         long generation = FastPulseTextWidths.generation();
         return this.cubeonclient$prepared
            .prepare(key, language, generation, () -> (PreparedText)original.call(new Object[]{text, x, y, color, shadow, background}));
      } else {
         return (PreparedText)original.call(new Object[]{text, x, y, color, shadow, background});
      }
   }

   @WrapMethod(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;")
   private PreparedText cubeonclient$prepareStyled(
      FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background, Operation<PreparedText> original
   ) {
      if (this.cubeonclient$eligible(x, y) && text != null) {
         int policy = FastPulseRenderPolicy.snapshot();
         if (policy < 0) {
            return (PreparedText)original.call(new Object[]{text, x, y, color, shadow, includeEmpty, background});
         }

         FastPulseGlyphSequence snapshot = FastPulseGlyphSequence.capture(text);
         if (snapshot == null) {
            return (PreparedText)original.call(new Object[]{text, x, y, color, shadow, includeEmpty, background});
         }

         Object key = List.of(policy, snapshot, x, y, color, shadow, includeEmpty, background);
         Object language = Language.getInstance();
         long generation = FastPulseTextWidths.generation();
         return this.cubeonclient$prepared
            .prepare(key, language, generation, () -> (PreparedText)original.call(new Object[]{snapshot, x, y, color, shadow, includeEmpty, background}));
      } else {
         return (PreparedText)original.call(new Object[]{text, x, y, color, shadow, includeEmpty, background});
      }
   }
}
