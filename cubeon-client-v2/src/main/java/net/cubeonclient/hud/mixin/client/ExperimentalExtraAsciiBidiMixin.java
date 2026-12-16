package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.language.FormattedBidiReorder;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.SubStringSource;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FormattedBidiReorder.class)
public abstract class ExperimentalExtraAsciiBidiMixin {
   @Inject(
      method = "reorder",
      at = @At(
         value = "INVOKE_ASSIGN",
         target = "Lnet/minecraft/network/chat/SubStringSource;create(Lnet/minecraft/network/chat/FormattedText;Lit/unimi/dsi/fastutil/ints/Int2IntFunction;Ljava/util/function/UnaryOperator;)Lnet/minecraft/network/chat/SubStringSource;"
      ),
      cancellable = true
   )
   private static void cubeonclient$ascii(FormattedText text, boolean rtl, CallbackInfoReturnable<FormattedCharSequence> cir, @Local SubStringSource source) {
      if (!rtl) {
         String plain = source.getPlainText();

         for (int i = 0; i < plain.length(); i++) {
            if (plain.charAt(i) < ' ' || plain.charAt(i) > '~') {
               return;
            }
         }

         cir.setReturnValue(FormattedCharSequence.composite(source.substring(0, plain.length(), false)));
      }
   }
}
