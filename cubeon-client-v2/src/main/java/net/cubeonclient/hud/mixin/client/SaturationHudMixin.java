package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.render.SaturationOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class SaturationHudMixin {
   @Inject(method = "extractFood", at = @At("TAIL"))
   private void cubeonclient$food(GuiGraphicsExtractor graphics, Player player, int y, int right, CallbackInfo ci) {
      SaturationOverlay.hunger(graphics, y, right);
   }

   @Inject(method = "extractHearts", at = @At("TAIL"))
   private void cubeonclient$health(
      GuiGraphicsExtractor graphics,
      Player player,
      int x,
      int y,
      int rowHeight,
      int regenerationIndex,
      float maxHealth,
      int health,
      int displayHealth,
      int absorption,
      boolean blink,
      CallbackInfo ci
   ) {
      SaturationOverlay.health(graphics, x, y, rowHeight);
   }
}
