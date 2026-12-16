package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class OwnNametagMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$ownName(LivingEntity entity, double distanceSquared, CallbackInfoReturnable<Boolean> cir) {
      Minecraft mc = Minecraft.getInstance();
      if (entity == mc.player) {
         cir.setReturnValue(
            NametagIconModule.showInThirdPerson()
               && (mc.gui.screen() == null || NametagIconModule.showWhileMenusOpen())
               && !mc.options.getCameraType().isFirstPerson()
               && !mc.gui.hud.isHidden()
               && !entity.isInvisibleTo(mc.player)
               && !entity.isVehicle()
         );
      }
   }
}
