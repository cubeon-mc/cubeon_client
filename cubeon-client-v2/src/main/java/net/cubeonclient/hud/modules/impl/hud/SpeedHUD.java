package net.cubeonclient.hud.modules.impl.hud;

import java.util.Locale;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.utils.PlayerUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SpeedHUD extends Module {
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final HudTextCache<String> text = new HudTextCache<>(100L);

   public SpeedHUD() {
      super("SpeedHUD", "Shows player movement speed", Category.HUD);
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      double speed = this.isHudSample() ? 4.3 : PlayerUtils.getSpeed();
      return String.format(Locale.ROOT, "Speed: %.1f m/s", speed);
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         this.drawHudText(graphics, this.text(), x, y, this.getHudAppearance().textColor());
         graphics.pose().popMatrix();
      }
   }

   @Override
   public int getHudWidth() {
      return mc.font.width(this.text()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
