package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalBlockEntityChecks;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class ExperimentalBlockEntityReloadMixin {
   @Inject(method = "onResourceManagerReload", at = @At("RETURN"))
   private void cubeonclient$reload(CallbackInfo ci) {
      ExperimentalBlockEntityChecks.RENDERERS.incrementAndGet();
   }
}
