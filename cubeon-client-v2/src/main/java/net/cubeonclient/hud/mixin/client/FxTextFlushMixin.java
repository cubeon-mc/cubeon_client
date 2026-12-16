package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.gui.FxText;
import net.cubeonclient.hud.gui.MenuShell;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public class FxTextFlushMixin {
   @Inject(method = "render", at = @At("HEAD"), require = 0)
   private void cubeonclient$flushMenuText(CallbackInfo ci) {
      FxText.flush();
      MenuShell.warm();
   }

   @Inject(method = "render", at = @At("RETURN"), require = 0)
   private void cubeonclient$menuTextFrameEnd(CallbackInfo ci) {
      FxText.endFrame();
   }
}
