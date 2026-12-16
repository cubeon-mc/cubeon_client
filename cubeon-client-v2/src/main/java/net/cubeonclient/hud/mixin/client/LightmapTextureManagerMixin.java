package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.FullbrightModule;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public abstract class LightmapTextureManagerMixin {
   @Inject(method = "render", at = @At("HEAD"))
   private void onRender(LightmapRenderState state, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         FullbrightModule fullbright = mm.getModule(FullbrightModule.class);
         if (fullbright != null && fullbright.isEnabled()) {
            state.brightness = fullbright.getStrength();
         }
      }
   }
}
