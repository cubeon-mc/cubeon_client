package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomCameraMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cubeonclient$zoom(CallbackInfoReturnable<Double> cir) {
        var manager = ModuleManager.getInstance();
        var module = manager == null ? null : manager.getModule(ZoomModule.class);
        if (module != null) cir.setReturnValue(module.applyZoom(cir.getReturnValueD()));
    }
}
