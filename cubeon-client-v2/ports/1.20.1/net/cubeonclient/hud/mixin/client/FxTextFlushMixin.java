package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public class FxTextFlushMixin {
 @Inject(method="render",at=@At("HEAD")) private void cubeonclient$flush(CallbackInfo ci){net.cubeonclient.hud.gui.FxText.flush();}
}
