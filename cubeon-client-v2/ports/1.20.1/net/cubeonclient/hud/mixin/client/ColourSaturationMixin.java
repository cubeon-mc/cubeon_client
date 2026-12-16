package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public class ColourSaturationMixin {
 @Inject(method="renderLevel",at=@At("TAIL")) private void cubeonclient$saturation(CallbackInfo ci){net.cubeonclient.hud.render.ColourSaturationPass.apply();}
}
