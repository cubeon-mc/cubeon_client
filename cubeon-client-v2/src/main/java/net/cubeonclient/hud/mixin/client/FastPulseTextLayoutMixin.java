package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulseTextLayouts;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Font.class)
public class FastPulseTextLayoutMixin {
   @Unique
   private static final boolean cubeonclient$layoutEnabled = !Boolean.getBoolean("cubeonclient.fastpulse.disableTextLayouts")
      && !FabricLoader.getInstance().isModLoaded("tekst");
   @Unique
   private final FastPulseTextLayouts cubeonclient$layouts = new FastPulseTextLayouts();

   @WrapMethod(method = "split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;")
   private List<FormattedCharSequence> cubeonclient$reuseLines(FormattedText text, int width, Operation<List<FormattedCharSequence>> original) {
      return cubeonclient$layoutEnabled && text != null && width > 0 && Minecraft.getInstance() != null && Minecraft.getInstance().isSameThread()
         ? this.cubeonclient$layouts
            .split(
               text,
               width,
               Language.getInstance(),
               FastPulseTextWidths.generation(),
               (detached, lineWidth) -> (List<FormattedCharSequence>)original.call(new Object[]{detached, lineWidth})
            )
         : (List)original.call(new Object[]{text, width});
   }
}
