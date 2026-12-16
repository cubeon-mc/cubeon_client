package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.TntTimerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TntRenderer.class)
public abstract class TntRendererMixin extends net.minecraft.client.renderer.entity.EntityRenderer<PrimedTnt> {
 protected TntRendererMixin(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx){super(ctx);}
 @Inject(method="render(Lnet/minecraft/world/entity/item/PrimedTnt;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
 private void cubeonclient$timer(PrimedTnt entity,float yaw,float tick,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
  var manager=ModuleManager.getInstance();var timer=manager==null?null:manager.getModule(TntTimerModule.class);
  if(timer!=null&&timer.isEnabled())renderNameTag(entity,timer.labelFor(entity.getFuse(),tick),pose,buffers,light);
 }
}
