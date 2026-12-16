package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.cubeonclient.hud.render.HandLoan;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemInHandRenderer.class)
public class HeldItemSizeMixin {
    @WrapMethod(method = "renderHandsWithItems")
    private void cubeonclient$preview(float tick, PoseStack pose, MultiBufferSource.BufferSource output, LocalPlayer player, int light, Operation<Void> original) {
        HandLoan loan = HandLoan.give(player, (ItemInHandRenderer)(Object)this);
        try { original.call(tick, pose, output, player, light); }
        finally { if (loan != null) loan.takeBack(); ShieldModule.unpose(); }
    }

    @WrapMethod(method = "renderArmWithItem")
    private void cubeonclient$scale(AbstractClientPlayer player, float tick, float xRot, InteractionHand hand,
            float attack, ItemStack item, float inverseHeight, PoseStack pose, MultiBufferSource output, int light, Operation<Void> original) {
        if (ShieldModule.governs(item) && ShieldModule.hidden()) return;
        float fall = ShieldModule.governs(item) ? (1 - ShieldModule.kept()) * ShieldModule.travel(player, hand) : 0;
        float scale = SmallItemsModule.scale(item);
        pose.pushPose();
        try {
            pose.translate(0, -fall, 0);
            if (scale < 1) {
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
                float side = arm == HumanoidArm.RIGHT ? 0.56F : -0.56F;
                float y = -0.52F - inverseHeight * 0.6F + 0.2F;
                pose.translate(side, y, -0.72F);
                pose.scale(scale, scale, scale);
                pose.translate(-side, -y, 0.72F);
            }
            original.call(player, tick, xRot, hand, attack, item, inverseHeight, pose, output, light);
        } finally { pose.popPose(); }
    }
}
