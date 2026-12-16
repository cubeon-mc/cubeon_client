package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class ZoomToolbarMixin {
   @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"), require = 0)
   private boolean cubeonclient$zoomKeepsToolbars(KeyMapping key, Operation<Boolean> original) {
      boolean down = (Boolean)original.call(new Object[]{key});
      if (down && key == Minecraft.getInstance().options.keySaveHotbarActivator) {
         ModuleManager manager = ModuleManager.getInstance();
         ZoomModule zoom = manager == null ? null : manager.getModule(ZoomModule.class);
         return zoom == null || !zoom.blocksSaveToolbar();
      } else {
         return down;
      }
   }
}
