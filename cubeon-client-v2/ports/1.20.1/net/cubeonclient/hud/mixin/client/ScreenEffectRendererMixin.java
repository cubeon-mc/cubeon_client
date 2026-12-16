package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.modules.impl.render.LowFireModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public class ScreenEffectRendererMixin {
    @Shadow private ItemStack itemActivationItem;

    @ModifyVariable(method = "renderItemActivationAnimation", at = @At("HEAD"), argsOnly = true)
    private float cubeonclient$clock(float tick) { return SmallItemsModule.popPartial(tick); }

    @WrapOperation(method = "renderItemActivationAnimation", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void cubeonclient$pop(PoseStack pose, float x, float y, float z, Operation<Void> original) {
        float factor = SmallItemsModule.popScale(itemActivationItem);
        original.call(pose, x * factor, y * factor, z * factor);
    }
}
