package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MemoryHUD extends Module {
   private final ModeSetting displayMode = this.register(new ModeSetting("display", "Display format", "percent", new String[]{"percent", "mb", "both"}));
   private final BooleanSetting colorByUsage = this.register(new BooleanSetting("color_by_usage", "Color by usage", false));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final HudTextCache<String> text = new HudTextCache<>(500L);
   private int percent;

   public MemoryHUD() {
      super("Memory", "Shows RAM/memory usage", Category.HUD);
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      Runtime runtime = Runtime.getRuntime();
      long maxMemory = this.isHudSample() ? 4294967296L : runtime.maxMemory();
      long totalMemory = runtime.totalMemory();
      long freeMemory = runtime.freeMemory();
      long usedMemory = this.isHudSample() ? 1073741824L : totalMemory - freeMemory;
      this.percent = (int)(usedMemory * 100L / maxMemory);
      long usedMB = usedMemory / 1048576L;
      long maxMB = maxMemory / 1048576L;

      return switch ((String)this.displayMode.getValue()) {
         case "mb" -> "Mem: " + usedMB + "/" + maxMB + " MB";
         case "both" -> "Mem: " + this.percent + "% (" + usedMB + "/" + maxMB + " MB)";
         default -> "Mem: " + this.percent + "%";
      };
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
      String text = this.text();
      int color = this.colorByUsage.getValue()
         ? (this.percent >= 90 ? 0xFFFF5F5F : (this.percent >= 70 ? ClientUi.DIM : ClientUi.ACCENT_HI))
         : this.getHudAppearance().textColor();
      this.drawHudText(graphics, text, x, y, color);
      graphics.pose().popMatrix();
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
