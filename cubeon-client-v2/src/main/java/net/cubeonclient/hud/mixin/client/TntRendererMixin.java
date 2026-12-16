package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.TntTimerModule;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TntRenderer.class)
public class TntRendererMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/item/PrimedTnt;Lnet/minecraft/client/renderer/entity/state/TntRenderState;F)V",
      at = @At("TAIL")
   )
   private void cubeonclient$tntTimer(PrimedTnt tnt, TntRenderState state, float partialTicks, CallbackInfo ci) {
      ModuleManager manager = ModuleManager.getInstance();
      TntTimerModule timer = manager == null ? null : manager.getModule(TntTimerModule.class);
      if (timer != null && timer.isEnabled()) {
         timer.label(state);
      }
   }
}
