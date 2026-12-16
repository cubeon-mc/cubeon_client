package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.cubeonclient.hud.performance.ExperimentalNameWidths;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubmitNodeCollection.class)
public class ExperimentalNameWidthsMixin {
   @Unique
   private ExperimentalNameWidths cubeonclient$nameWidths;

   @WrapOperation(
      method = "submitNameTag",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I")
   )
   private int cubeonclient$nameWidth(Font font, FormattedText text, Operation<Integer> original) {
      if (ExperimentalNameWidths.ENABLED && RenderSystem.isOnRenderThread() && font.getClass() == Font.class) {
         if (this.cubeonclient$nameWidths == null) {
            this.cubeonclient$nameWidths = new ExperimentalNameWidths();
         }

         return this.cubeonclient$nameWidths
            .width(text, font, Language.getInstance(), FastPulseTextWidths.generation(), value -> (Integer)original.call(new Object[]{font, value}));
      } else {
         return (Integer)original.call(new Object[]{font, text});
      }
   }
}
