package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.modules.impl.hud.CPSCounter;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseButtonMixin {
   @Inject(method = "onButton", at = @At("HEAD"), require = 0)
   private void cubeonclient$button(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
      if (action == 1 || action == 0) {
         boolean down = action == 1;
         GameplayInput.onMouseButton(button.button(), down);
         if (down) {
            CPSCounter.onMousePress(button.button());
         }
      }
   }
}
