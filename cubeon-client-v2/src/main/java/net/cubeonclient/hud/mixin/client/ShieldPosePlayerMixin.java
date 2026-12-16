package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public class ShieldPosePlayerMixin {
   @ModifyReturnValue(method = "isUsingItem", at = @At("RETURN"), require = 0)
   private boolean cubeonclient$posedUsing(boolean using) {
      return using || ShieldModule.posed((LivingEntity)(Object)this);
   }

   @ModifyReturnValue(method = "getUsedItemHand", at = @At("RETURN"), require = 0)
   private InteractionHand cubeonclient$posedHand(InteractionHand hand) {
      return ShieldModule.posed((LivingEntity)(Object)this) ? ShieldModule.posedHand() : hand;
   }
}
