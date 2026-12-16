package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public class ShieldPoseLivingMixin {
   @ModifyReturnValue(method = "getUseItem", at = @At("RETURN"), require = 0)
   private ItemStack cubeonclient$posedStack(ItemStack stack) {
      return ShieldModule.posed((LivingEntity)(Object)this) ? ShieldModule.posedStack() : stack;
   }

   @ModifyReturnValue(method = "getUseItemRemainingTicks", at = @At("RETURN"), require = 0)
   private int cubeonclient$posedTimeLeft(int ticks) {
      return ShieldModule.posed((LivingEntity)(Object)this) ? 20 : ticks;
   }
}
