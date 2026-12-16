package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.api.commands.RenderPass;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.Particles;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public class WeatherRendererMixin {
   @Inject(
      method = "render(Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderWeather(WeatherRenderState state, RenderPass renderPass, CallbackInfo ci) {
      cancelWhenWeatherIsHidden(ci);
   }

   @Inject(
      method = "renderOit(Lnet/minecraft/client/renderer/oit/OitStage;Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderWeatherOit(OitStage oitStage, WeatherRenderState state, RenderPass renderPass, CallbackInfo ci) {
      cancelWhenWeatherIsHidden(ci);
   }

   private static void cancelWhenWeatherIsHidden(CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         Particles module = mm.getModule(Particles.class);
         if (module != null && module.isEnabled()) {
            if (!module.shouldShowWeather()) {
               ci.cancel();
            }
         }
      }
   }
}
