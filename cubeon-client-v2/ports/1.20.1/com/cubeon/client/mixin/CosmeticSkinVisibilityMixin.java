package com.cubeon.client.mixin;

import com.cubeon.client.cosmetics.CosmeticPlayers;
import com.cubeon.client.cosmetics.CosmeticSkinCoverage;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class CosmeticSkinVisibilityMixin {
   @Inject(method = "isModelPartShown", at = @At("RETURN"), cancellable = true)
   private void cubeon$coveredLayer(@Coerce Object part, CallbackInfoReturnable<Boolean> ci) {
      if ((Boolean)ci.getReturnValue() && part instanceof Enum<?> value && CosmeticSkinCoverage.hidden(CosmeticPlayers.selection((Player)(Object)this), value.name())) {
         ci.setReturnValue(false);
      }
   }
}
