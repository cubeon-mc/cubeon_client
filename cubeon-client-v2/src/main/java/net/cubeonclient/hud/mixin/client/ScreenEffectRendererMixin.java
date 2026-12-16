package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.modules.impl.render.LowFireModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
   @ModifyExpressionValue(
      method = "submit",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;isOnFire:Z", opcode = 180),
      require = 0
   )
   private boolean cubeonclient$showFlames(boolean onFire) {
      if (onFire) {
         return true;
      }

      try {
         return LowFireModule.previewing();
      } catch (RuntimeException failure) {
         return false;
      }
   }

   @WrapMethod(method = "submitFire", require = 0)
   private static void cubeonclient$lowFire(PoseStack poseStack, SubmitNodeCollector output, TextureAtlasSprite sprite, Operation<Void> original) {
      float kept;
      try {
         if (LowFireModule.hidden()) {
            return;
         }

         kept = LowFireModule.kept();
      } catch (RuntimeException failure) {
         kept = 1.0F;
      }

      if (kept >= 1.0F) {
         original.call(new Object[]{poseStack, output, sprite});
      } else {
         poseStack.pushPose();

         try {
            poseStack.translate(0.0F, -(1.0F - kept) * 0.60557973F, 0.0F);
            original.call(new Object[]{poseStack, output, sprite});
         } finally {
            poseStack.popPose();
         }
      }
   }

   @ModifyVariable(method = "renderItemActivationAnimation", at = @At("HEAD"), argsOnly = true, require = 0)
   private float cubeonclient$popClock(float partialTick) {
      try {
         return SmallItemsModule.popPartial(partialTick);
      } catch (RuntimeException failure) {
         return partialTick;
      }
   }

   @WrapOperation(
      method = "renderItemActivationAnimation",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"),
      require = 0
   )
   private void cubeonclient$smallPop(PoseStack poseStack, float x, float y, float z, Operation<Void> original, @Local(argsOnly = true) PlayerRenderState player) {
      float factor = 1.0F;

      try {
         if (player != null && player.itemActivation != null) {
            factor = SmallItemsModule.popScale(player.itemActivation.item);
         }
      } catch (RuntimeException failure) {
         factor = 1.0F;
      }

      original.call(new Object[]{poseStack, x * factor, y * factor, z * factor});
   }
}
