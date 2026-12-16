package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.render.SaturationOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class SaturationHudMixin {
   @Inject(method="renderPlayerHealth",at=@At("TAIL"))
   private void cubeonclient$food(GuiGraphics graphics,CallbackInfo ci){
      var mc=net.minecraft.client.Minecraft.getInstance();
      SaturationOverlay.hunger(graphics,mc.getWindow().getGuiScaledHeight()-39,mc.getWindow().getGuiScaledWidth()/2+91);
   }

   @Inject(method = "renderHearts", at = @At("TAIL"))
   private void cubeonclient$health(
      GuiGraphics graphics,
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
