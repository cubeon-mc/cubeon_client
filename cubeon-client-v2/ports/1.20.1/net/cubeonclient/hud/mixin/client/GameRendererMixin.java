package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.modules.impl.render.NoHurtCam;
import net.cubeonclient.hud.render.MenuBlur;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;



import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void onBobHurt(PoseStack poseStack, float tick, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         NoHurtCam noHurtCam = mm.getModule(NoHurtCam.class);
         if (noHurtCam != null && noHurtCam.isEnabled()) {
            ci.cancel();
         }
      }
   }
}
