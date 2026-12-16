package net.cubeonclient.hud.modules.impl.hud;

import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.layout.CompassStrip;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DirectionHUD extends Module {
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));

   public DirectionHUD() {
      super("DirectionHUD", "Shows facing direction and yaw", Category.HUD);
   }

   @Override
   public void onRender(final GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
         int x = this.getHudX() - 5;
         int y = this.getHudY() - 4;
         float scale = this.getHudScale();
         int[] bounds = this.getHudBounds();
         DisplaySpace.enableScissor(graphics, bounds[0], bounds[1], bounds[0] + bounds[2], bounds[1] + bounds[3]);
         graphics.pose().pushMatrix();
         graphics.pose().translate(this.getHudX(), this.getHudY());
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-this.getHudX(), -this.getHudY());

         try {
            if (this.background.isEnabled()) {
               this.drawHudPanel(graphics, x, y, this.getHudWidth(), this.getHudHeight());
            }

            CompassStrip.draw(
               new CompassStrip.Renderer() {
                  @Override
                  public void text(String text, float centerX, float top, float size, int color) {
                     graphics.pose().pushMatrix();
                     graphics.pose().translate(centerX, top);
                     graphics.pose().scale(size, size);
                     DirectionHUD.this.drawHudLabel(
                        graphics, text, -DirectionHUD.mc.font.width(text) / 2, 0, DirectionHUD.this.getHudAppearance().textColor((color >>> 24) / 255.0F)
                     );
                     graphics.pose().popMatrix();
                  }

                  @Override
                  public void rect(float left, float top, float width, float height, int color) {
                     graphics.pose().pushMatrix();
                     graphics.pose().translate(left, top);
                     graphics.pose().scale(width, height);
                     graphics.fill(0, 0, 1, 1, DirectionHUD.this.getHudAppearance().textColor((color >>> 24) / 255.0F));
                     graphics.pose().popMatrix();
                  }
               },
               this.isHudSample() ? 0.0F : CompassStrip.interpolate(mc.player.yRotO, mc.player.getYRot(), tickDelta),
               x,
               y
            );
         } finally {
            graphics.pose().popMatrix();
            DisplaySpace.disableScissor(graphics);
         }
      }
   }

   @Override
   public int getHudWidth() {
      return 240;
   }

   @Override
   public int getHudHeight() {
      return 30;
   }
}
