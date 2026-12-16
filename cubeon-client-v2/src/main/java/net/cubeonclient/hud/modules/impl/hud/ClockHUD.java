package net.cubeonclient.hud.modules.impl.hud;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ClockHUD extends Module {
   private final ModeSetting format = this.register(new ModeSetting("format", "Time format", "24h", new String[]{"24h", "12h", "24h_seconds", "12h_seconds"}));
   private final BooleanSetting showDate = this.register(new BooleanSetting("show_date", "Show date", false));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final SimpleDateFormat format24h = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
   private final SimpleDateFormat format12h = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
   private final SimpleDateFormat format24hSec = new SimpleDateFormat("HH:mm:ss", Locale.ENGLISH);
   private final SimpleDateFormat format12hSec = new SimpleDateFormat("h:mm:ss a", Locale.ENGLISH);
   private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH);
   private final HudTextCache<String> text = new HudTextCache<>(100L);

   public ClockHUD() {
      super("Clock", "Shows the current real-world time", Category.HUD);
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      Date now = new Date(this.isHudSample() ? 1735734896000L : System.currentTimeMillis());
      String time = this.getFormattedTime(now);
      if (this.showDate.isEnabled()) {
         time = this.dateFormat.format(now) + " " + time;
      }

      return time;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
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

   private String getFormattedTime(Date date) {
      return switch ((String)this.format.getValue()) {
         case "12h" -> this.format12h.format(date);
         case "24h_seconds" -> this.format24hSec.format(date);
         case "12h_seconds" -> this.format12hSec.format(date);
         default -> this.format24h.format(date);
      };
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
