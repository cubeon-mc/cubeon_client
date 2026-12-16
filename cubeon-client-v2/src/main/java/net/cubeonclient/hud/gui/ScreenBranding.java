package net.cubeonclient.hud.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.cubeonclient.hud.layout.ScreenBrandingLayout;
import net.cubeonclient.hud.mixin.client.BrandingContainerAccessor;
import net.cubeonclient.hud.servers.ScreenHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

public final class ScreenBranding {
   private ScreenBranding() {
   }

   public static void install() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         if (screen instanceof AbstractContainerScreen || screen instanceof OptionsScreen || screen instanceof OptionsSubScreen) {
            ScreenHooks.afterDraw(screen, ScreenBranding::draw);
         }
      });
   }

   private static void draw(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      if (ScreenBrandingLayout.fits(screen.width, screen.height)) {
         if (!(
            screen instanceof BrandingContainerAccessor box
               && (
                  ScreenBrandingLayout.overlaps(
                        screen.width, screen.height, box.cubeonclient$left(), box.cubeonclient$top(), box.cubeonclient$width(), box.cubeonclient$height()
                     )
                     || box.cubeonclient$hoveredSlot() != null && box.cubeonclient$hoveredSlot().hasItem()
               )
         )) {
            if (!ScreenBrandingLayout.hovered(mouseX, mouseY, ScreenBrandingLayout.x(screen.width), ScreenBrandingLayout.y(screen.height), 24, 24)) {
               for (AbstractWidget widget : ScreenHooks.widgets(screen)) {
                  if (widget.visible && blocked(screen, mouseX, mouseY, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight())) {
                     return;
                  }
               }

               Fx.image(graphics, Fx.CUBEON_MARK, ScreenBrandingLayout.x(screen.width), ScreenBrandingLayout.y(screen.height), 24, 24, -1);
            }
         }
      }
   }

   private static boolean blocked(Screen screen, int mouseX, int mouseY, int x, int y, int w, int h) {
      return ScreenBrandingLayout.overlaps(screen.width, screen.height, x, y, w, h) || ScreenBrandingLayout.hovered(mouseX, mouseY, x, y, w, h);
   }
}
