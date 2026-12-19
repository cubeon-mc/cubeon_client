package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.FullbrightModule;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapTextureManagerMixin {
   @Shadow private boolean needsUpdate;
   @Unique private boolean cubeonclient$fullbright;

   @Inject(method = "extract(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V",
           at = @At("HEAD"))
   private void onExtractStart(LightmapRenderState state, float tickDelta, CallbackInfo ci) {
      ModuleManager manager = ModuleManager.getInstance();
      FullbrightModule module = manager == null ? null : manager.getModule(FullbrightModule.class);
      boolean enabled = module != null && module.isEnabled();
      if (cubeonclient$fullbright != enabled) {
         cubeonclient$fullbright = enabled;
         needsUpdate = true;
      }
   }

   @Inject(method = "extract(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V",
           at = @At("RETURN"))
   private void onExtractEnd(LightmapRenderState state, float tickDelta, CallbackInfo ci) {
      if (!state.needsUpdate) return;
      ModuleManager manager = ModuleManager.getInstance();
      FullbrightModule module = manager == null ? null : manager.getModule(FullbrightModule.class);
      if (module != null && module.isEnabled()) {
         state.brightness = module.getStrength();
      }
   }
}
