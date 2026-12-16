package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.modules.impl.movement.SprintModule;
import net.cubeonclient.hud.modules.impl.player.ToggleSneak;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
   private boolean cubeonclient$heldKeys(KeyMapping key, Operation<Boolean> original) {
      boolean down = (Boolean)original.call(new Object[]{key});
      Options options = Minecraft.getInstance().options;
      if (key == options.keySprint) {
         return SprintModule.filterSprint(down);
      } else {
         return key == options.keyShift ? ToggleSneak.filterSneak(down) : down;
      }
   }
}
