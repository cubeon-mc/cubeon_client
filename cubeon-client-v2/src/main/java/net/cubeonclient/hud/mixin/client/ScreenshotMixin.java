package net.cubeonclient.hud.mixin.client;

import java.util.function.Consumer;
import net.cubeonclient.hud.screenshot.ScreenshotActions;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Screenshot.class)
public class ScreenshotMixin {
   @ModifyArg(
      method = "grab(Lnet/minecraft/client/Minecraft;Z)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V"
      ),
      index = 2
   )
   private static Consumer<Component> cubeonclient$copyAndButtons(Consumer<Component> chat) {
      return ScreenshotActions.wrap(chat);
   }
}
