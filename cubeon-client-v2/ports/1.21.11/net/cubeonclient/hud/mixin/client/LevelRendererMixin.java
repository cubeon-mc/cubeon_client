package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.render.BlockOverlayRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.LevelRenderState;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "renderBlockOutline", at = @At("HEAD"), cancellable = true)
    private void cubeonclient$outline(CallbackInfo ci, @Local(argsOnly = true) LevelRenderState state) {
        if (BlockOverlayRenderer.replacesVanillaOutline(state.blockOutlineRenderState)) ci.cancel();
    }
}
