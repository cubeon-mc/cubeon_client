package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.LevelRenderer;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.Particles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LevelRenderer.class)
public class WeatherRendererMixin {
 @Inject(method="renderSnowAndRain",at=@At("HEAD"),cancellable=true) private void cubeonclient$weather(CallbackInfo ci){
  var manager=ModuleManager.getInstance();var module=manager==null?null:manager.getModule(Particles.class);
  if(module!=null && module.isEnabled() && !module.shouldShowWeather())ci.cancel();
 }
}
