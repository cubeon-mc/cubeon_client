package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.cubeonclient.hud.core.GameplayInput;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyPressMixin {
   @Inject(method = "keyPress", at = @At("HEAD"), require = 0)
   private void cubeonclient$key(long window, int action, KeyEvent event, CallbackInfo ci) {
      if (action == 1 || action == 0) {
         GameplayInput.onKey(event.key(), action == 1, event.modifiers());
      }
   }

   @WrapWithCondition(
      method = "keyPress",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;toggleDebugOverlay()V")
   )
   private boolean cubeonclient$allowDebugOverlay(DebugScreenEntryList entries) {
      Minecraft client = Minecraft.getInstance();
      return client.level != null && client.player != null;
   }
}
