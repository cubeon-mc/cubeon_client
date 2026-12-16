package net.cubeonclient.hud.modules.impl.render;

import com.cubeon.client.ui.ClientUi;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingOverlay extends Module {
   private final BooleanSetting colorCoded = this.register(new BooleanSetting("color_coded", "Color code by ping quality", true));
   private final BooleanSetting showMs = this.register(new BooleanSetting("show_ms", "Show 'ms' suffix", true));
   private final ColorSetting textColor = this.register(new ColorSetting("text_color", "Static ping text color", 255, 255, 255));
   private final BooleanSetting textShadow = this.register(new BooleanSetting("text_shadow", "Draw a shadow behind ping text", true));

   public PingOverlay() {
      super("PingOverlay", "Show numeric ping on the player list", Category.RENDER);
      this.textColor.visibleWhen(() -> !this.colorCoded.getValue());
   }

   public String formatPing(int latency) {
      if (latency <= 0) {
         return "?";
      } else {
         return this.showMs.isEnabled() ? latency + "ms" : String.valueOf(latency);
      }
   }

   public int getPingColor(int latency) {
      if (!this.colorCoded.isEnabled()) {
         return this.textColor.getRGB();
      } else if (latency <= 0) {
         return ClientUi.FAINT;
      } else if (latency < 75) {
         return ClientUi.ACCENT_HI;
      } else if (latency < 150) {
         return ClientUi.ACCENT;
      } else if (latency < 300) {
         return ClientUi.DIM;
      } else {
         return latency < 600 ? 0xFFFF9E9E : 0xFFFF5F5F;
      }
   }

   public int columnWidth(int vanilla) {
      int highest = 999;
      if (mc.getConnection() != null) {
         for (PlayerInfo info : mc.getConnection().getListedOnlinePlayers()) {
            highest = Math.max(highest, info.getLatency());
         }
      }

      return Math.max(vanilla, mc.font.width(this.formatPing(highest)) + 4);
   }

   public boolean hasTextShadow() {
      return this.textShadow.getValue();
   }
}
