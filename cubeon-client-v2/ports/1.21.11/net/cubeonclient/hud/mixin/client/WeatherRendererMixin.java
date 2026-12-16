package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.Particles;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public class WeatherRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void cubeonclient$weather(CallbackInfo ci) {
        var manager = ModuleManager.getInstance();
        Particles module = manager == null ? null : manager.getModule(Particles.class);
        if (module != null && module.isEnabled() && !module.shouldShowWeather()) ci.cancel();
    }
}
