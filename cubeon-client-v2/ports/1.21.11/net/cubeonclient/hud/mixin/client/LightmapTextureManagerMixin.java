package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.FullbrightModule;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class LightmapTextureManagerMixin {
    @ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE",
            target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
    private float cubeonclient$brightness(float brightness) {
        var manager = ModuleManager.getInstance();
        var module = manager == null ? null : manager.getModule(FullbrightModule.class);
        return module != null && module.isEnabled() ? module.getStrength() : brightness;
    }
}
