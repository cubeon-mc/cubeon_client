package net.cubeonclient.hud.mixin.client;

import java.util.List;
import net.cubeonclient.hud.shulker.ShulkerTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public class ShulkerTooltipDrawMixin {
   @Inject(
      method = "renderTooltipInternal",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private void cubeonclient$shulkerPanel(
      Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, CallbackInfo info
   ) {
      for (ClientTooltipComponent component : components) {
         if (component instanceof ShulkerTooltip.Component panel) {
            info.cancel();

            try {
               panel.drawWhole((GuiGraphics)(Object)this, font, x, y, positioner);
            } catch (RuntimeException var13) {
            }

            return;
         }
      }
   }
}
