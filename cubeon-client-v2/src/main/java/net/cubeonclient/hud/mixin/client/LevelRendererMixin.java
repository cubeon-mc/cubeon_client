package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.render.BlockOverlayRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
   @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubeonclient$ownBlockOutline(PoseStack poseStack, SubmitNodeCollector output, LevelRenderState state, CallbackInfo ci) {
      if (BlockOverlayRenderer.replacesVanillaOutline(state.blockOutlineRenderState)) {
         ci.cancel();
      }
   }

}
