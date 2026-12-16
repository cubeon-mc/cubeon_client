package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.chat.ChatLines;
import net.cubeonclient.hud.chat.WaypointLinks;
import net.cubeonclient.hud.screenshot.ScreenshotActions;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
   @Inject(method = "handleComponentClicked(Lnet/minecraft/network/chat/Style;Z)Z", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$screenshotCopy(Style style, boolean insert, CallbackInfoReturnable<Boolean> cir) {
      if (style != null && (ScreenshotActions.clicked(style.getClickEvent()) || WaypointLinks.clicked(style.getClickEvent()))) {
         cir.setReturnValue(true);
      }
   }

   @WrapOperation(
      method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/CommandSuggestions;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;)Z"
      )
   )
   private boolean cubeonclient$chatClick(CommandSuggestions suggestor, MouseButtonEvent event, Operation<Boolean> original) {
      return original.call(new Object[]{suggestor, event}) ? true : ChatLines.click((Screen)(Object)this, event.x(), event.y(), event.button());
   }
}
