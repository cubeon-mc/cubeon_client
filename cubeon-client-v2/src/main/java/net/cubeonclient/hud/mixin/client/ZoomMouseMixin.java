package net.cubeonclient.hud.mixin.client;

import com.cubeon.client.hud.Zoom;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.FreelookModule;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class ZoomMouseMixin {
   @Unique
   private final Zoom.LookSmoother cubeonclient$zoomLook = new Zoom.LookSmoother();

   @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), require = 0)
   private void cubeonclient$zoomSensitivity(LocalPlayer player, double yaw, double pitch, Operation<Void> original) {
      ModuleManager manager = ModuleManager.getInstance();
      ZoomModule zoom = manager == null ? null : manager.getModule(ZoomModule.class);
      cubeonclient$zoomLook.apply(yaw, pitch, zoom != null && zoom.held());
      original.call(player, cubeonclient$zoomLook.x, cubeonclient$zoomLook.y);
   }

   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$scrollZoom(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (FreelookModule.consumeScroll(vertical)) {
         ci.cancel();
         return;
      }
      ModuleManager manager = ModuleManager.getInstance();
      ZoomModule zoom = manager == null ? null : manager.getModule(ZoomModule.class);
      if (zoom != null && zoom.scroll(vertical)) {
         ci.cancel();
      }
   }
}
