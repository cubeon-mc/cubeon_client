package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.modules.impl.hud.ComboCounter;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class AttackMixin {
   @Inject(method = "attack", at = @At("HEAD"))
   private void cubeonclient$onAttack(Player player, Entity target, CallbackInfo ci) {
      ComboCounter comboCounter = ComboCounter.getInstance();
      if (comboCounter != null && comboCounter.isEnabled()) {
         comboCounter.onHit(target);
      }
   }
}
