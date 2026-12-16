package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.TntTimerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MinecartRenderer.class)
public abstract class ClassicMinecartTimerMixin extends net.minecraft.client.renderer.entity.EntityRenderer<AbstractMinecart> {
 protected ClassicMinecartTimerMixin(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx){super(ctx);}
 @Inject(method="render(Lnet/minecraft/world/entity/vehicle/AbstractMinecart;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
 private void cubeonclient$timer(AbstractMinecart entity,float yaw,float tick,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
  if(!(entity instanceof MinecartTNT cart)||cart.getFuse()<0)return;
  var manager=ModuleManager.getInstance();var timer=manager==null?null:manager.getModule(TntTimerModule.class);
  if(timer!=null&&timer.isEnabled())renderNameTag(entity,timer.labelFor(cart.getFuse(),tick),pose,buffers,light);
 }
}
