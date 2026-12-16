package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$AlphaCalculator")
public interface ChatFadeMixin {
   @ModifyExpressionValue(method = "lambda$timeBased$0", at = @At(value = "CONSTANT", args = "doubleValue=200.0"), require = 0)
   private static double cubeonclient$fadeLater(double vanilla) {
      return vanilla * ChatModule.linger();
   }
}
