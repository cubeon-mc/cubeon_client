package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.cubeonclient.hud.render.HandLoan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class HeldItemSizeMixin {
   @WrapMethod(method = "submitHandsWithItems", require = 0)
   private void cubeonclient$lendForPreview(
      float partialTick,
      PoseStack poseStack,
      SubmitNodeCollector output,
      PlayerRenderState player,
      FirstPersonHandsAndItemsRenderState hands,
      Operation<Void> original
   ) {
      HandLoan loan = null;

      try {
         try {
            loan = HandLoan.give(player, hands);
         } catch (RuntimeException failure) {
            loan = null;
         }

         original.call(new Object[]{partialTick, poseStack, output, player, hands});
      } finally {
         if (loan != null) {
            loan.takeBack();
         }

         ShieldModule.unpose();
      }
   }

   @WrapMethod(method = "submitArmWithItem", require = 0)
   private void cubeonclient$lowerAndShrink(
      PlayerRenderState player,
      FirstPersonHandsAndItemsRenderState hands,
      float partialTick,
      float xRot,
      InteractionHand hand,
      float attack,
      ItemStack item,
      float inverseArmHeight,
      PoseStack poseStack,
      SubmitNodeCollector output,
      int light,
      Operation<Void> original
   ) {
      float fall = 0.0F;
      float scale = 1.0F;

      try {
         if (ShieldModule.governs(item)) {
            if (ShieldModule.hidden()) {
               return;
            }

            float kept = ShieldModule.kept();
            LocalPlayer me = Minecraft.getInstance().player;
            if (kept < 1.0F && me != null) {
               fall = (1.0F - kept) * ShieldModule.travel(me, hand);
            }
         }

         scale = SmallItemsModule.scale(item);
      } catch (RuntimeException failure) {
         fall = 0.0F;
         scale = 1.0F;
      }

      if (fall <= 0.0F && scale >= 1.0F) {
         original.call(new Object[]{player, hands, partialTick, xRot, hand, attack, item, inverseArmHeight, poseStack, output, light});
      } else {
         poseStack.pushPose();

         try {
            try {
               if (fall > 0.0F) {
                  poseStack.translate(0.0F, -fall, 0.0F);
               }

               if (scale < 1.0F) {
                  HumanoidArm main = player != null && player.avatarRenderState != null && player.avatarRenderState.mainArm != null
                     ? player.avatarRenderState.mainArm
                     : HumanoidArm.RIGHT;
                  HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
                  float side = arm == HumanoidArm.RIGHT ? 0.56F : -0.56F;
                  float y = -0.52F + inverseArmHeight * -0.6F + 0.2F;
                  poseStack.translate(side, y, -0.72F);
                  poseStack.scale(scale, scale, scale);
                  poseStack.translate(-side, -y, 0.72F);
               }
            } catch (RuntimeException failure) {
               poseStack.popPose();
               poseStack.pushPose();
            }

            original.call(new Object[]{player, hands, partialTick, xRot, hand, attack, item, inverseArmHeight, poseStack, output, light});
         } finally {
            poseStack.popPose();
         }
      }
   }
}
