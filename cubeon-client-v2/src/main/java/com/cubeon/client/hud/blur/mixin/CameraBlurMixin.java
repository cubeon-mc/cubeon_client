package com.cubeon.client.hud.blur.mixin;

import com.cubeon.client.hud.blur.CameraBlurRenderer;
import net.cubeonclient.hud.modules.impl.render.MotionBlurModule;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional world-only pass; the GUI is drawn after this hook. */
@Mixin(value = GameRenderer.class, priority = 900)
public abstract class CameraBlurMixin {
    @Shadow @Final private GameRenderState gameRenderState;

    @Inject(method = "render()V", at = @At("HEAD"))
    private void cubeon$frame(CallbackInfo ci) { CameraBlurRenderer.beginFrame(MotionBlurModule.activeStrength()); }
    // Level and shader-pack passes have finished resolving the world target here.
    @Inject(method = "render()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void cubeon$blur(CallbackInfo ci) {
        if (this.gameRenderState.shouldRenderLevel) {
            CameraBlurRenderer.render((GameRenderer)(Object)this, MotionBlurModule.activeStrength());
        }
    }
    @Inject(method = "close", at = @At("HEAD"))
    private void cubeon$close(CallbackInfo ci) { CameraBlurRenderer.shutdown(); }
}
