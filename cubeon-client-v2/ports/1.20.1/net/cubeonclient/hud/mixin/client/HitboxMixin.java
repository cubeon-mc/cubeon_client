package net.cubeonclient.hud.mixin.client;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.HitboxModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EntityRenderDispatcher.class)
public class HitboxMixin {
 @Inject(method="renderHitbox",at=@At("HEAD"),cancellable=true)
 private static void cubeonclient$hitbox(PoseStack pose,VertexConsumer vertices,Entity entity,float tick,CallbackInfo ci){
  var manager=ModuleManager.getInstance();var module=manager==null?null:manager.getModule(HitboxModule.class);
  if(module!=null && module.isEnabled()){if(!net.minecraft.client.Minecraft.getInstance().showOnlyReducedInfo())module.renderCustomHitbox(pose,vertices,entity,tick);ci.cancel();}
 }
}
