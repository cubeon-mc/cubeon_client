package net.cubeonclient.hud.mixin.client;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.cubeonclient.hud.modules.impl.render.LowFireModule;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(ScreenEffectRenderer.class)
public class ClassicFireMixin {
 @ModifyExpressionValue(method="renderScreenEffect",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
 private static boolean cubeonclient$preview(boolean burning){return burning||LowFireModule.previewing();}
 @WrapMethod(method="renderFire") private static void cubeonclient$fire(Minecraft mc,PoseStack pose,Operation<Void> original){
  if(LowFireModule.hidden())return;pose.pushPose();try{pose.translate(0,-(1-LowFireModule.kept())*0.60557973F,0);original.call(mc,pose);}finally{pose.popPose();}
 }
}
