package net.cubeonclient.hud.modules.impl.hud;

import java.util.Locale;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.render.TimeChanger;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DayCounter extends Module {
   private final BooleanSetting showLabel = this.register(new BooleanSetting("show_label", "Show 'Day' label", true));
   private final BooleanSetting showTime = this.register(new BooleanSetting("show_time", "Show in-game time", false));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final HudTextCache<String> text = new HudTextCache<>(250L);

   public DayCounter() {
      super("DayCounter", "Shows in-game day count", Category.HUD);
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      if (!this.isHudSample() && mc.level == null) {
         return "";
      }

      long worldTime = this.isHudSample() ? 246000L : TimeChanger.realClockTime(mc.level);
      long day = worldTime / 24000L + 1L;
      StringBuilder text = new StringBuilder();
      if (this.showLabel.isEnabled()) {
         text.append("Day: ");
      }

      text.append(day);
      if (this.showTime.isEnabled()) {
         int hours = (int)(worldTime % 24000L / 1000L + 6L) % 24;
         int minutes = (int)(worldTime % 1000L * 60L / 1000L);
         text.append(String.format(Locale.ROOT, " (%02d:%02d)", hours, minutes));
      }

      return text.toString();
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame() && mc.level != null) {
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
      return !this.isHudSample() && mc.level == null ? 60 : mc.font.width(this.text()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
