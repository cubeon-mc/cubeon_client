package com.cubeon.client.hud.blur.mixin;

import com.cubeon.client.hud.blur.CameraBlurRenderer;
import net.cubeonclient.hud.modules.impl.render.MotionBlurModule;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, priority = 900)
public class CameraBlurMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void cubeon$frame(CallbackInfo ci) { CameraBlurRenderer.beginFrame(MotionBlurModule.activeStrength()); }
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void cubeon$blur(CallbackInfo ci) { CameraBlurRenderer.render((GameRenderer)(Object)this, MotionBlurModule.activeStrength()); }
    @Inject(method = "close", at = @At("HEAD"))
    private void cubeon$close(CallbackInfo ci) { CameraBlurRenderer.shutdown(); }
}
