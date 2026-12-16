package net.cubeonclient.hud.modules.impl.hud;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.render.SaturationOverlay;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SaturationHUD extends Module {
   private final ModeSetting displayMode = this.register(
      new ModeSetting(
         "display_mode", "Vanilla bar overlays or the movable classic widget", "Vanilla HUD Overlay", new String[]{"Vanilla HUD Overlay", "Classic Widget"}
      )
   );
   private final BooleanSetting saturationOverlay = this.register(new BooleanSetting("saturation_overlay", "Gold marks show current saturation", true));
   private final BooleanSetting exhaustionIndicator = this.register(
      new BooleanSetting("exhaustion_indicator", "Purple exhaustion meter when authoritative server data is available", true)
   );
   private final BooleanSetting foodPreview = this.register(new BooleanSetting("food_preview", "Cyan marks preview the held food", true));
   private final BooleanSetting healthPreview = this.register(
      new BooleanSetting("health_restoration_preview", "Estimated healing; requires known natural regeneration rules", true)
   );
   private final BooleanSetting foodTooltips = this.register(new BooleanSetting("food_tooltips", "Food and saturation restoration icons in tooltips", true));
   private final BooleanSetting debugInformation = this.register(new BooleanSetting("debug_information", "Hunger, saturation and exhaustion in F3", true));
   private final BooleanSetting showBar = this.register(new BooleanSetting("show_bar", "Show progress bar", true));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private String satText;
   private float satTextSaturation;
   private int satTextFood;

   public SaturationHUD() {
      super("Saturation", "Shows hidden hunger saturation", Category.HUD);
      BooleanSupplier widget = () -> this.displayMode.is("Classic Widget");
      this.getHudAppearance().visibleWhen(widget);
      this.showBar.visibleWhen(widget);
      BooleanSupplier overlay = () -> this.displayMode.is("Vanilla HUD Overlay");
      this.saturationOverlay.visibleWhen(overlay);
      this.exhaustionIndicator.visibleWhen(overlay);
      this.foodPreview.visibleWhen(overlay);
      this.healthPreview.visibleWhen(overlay);
   }

   @Override
   public boolean isHudVisible() {
      return this.displayMode.is("Classic Widget");
   }

   public boolean overlay() {
      return this.isEnabled() && this.displayMode.is("Vanilla HUD Overlay");
   }

   public boolean saturationOverlay() {
      return this.saturationOverlay.getValue();
   }

   public boolean exhaustionIndicator() {
      return this.exhaustionIndicator.getValue();
   }

   public boolean foodPreview() {
      return this.foodPreview.getValue();
   }

   public boolean healthPreview() {
      return this.healthPreview.getValue();
   }

   public boolean foodTooltips() {
      return this.foodTooltips.getValue();
   }

   public boolean debugInformation() {
      return this.debugInformation.getValue();
   }

   @Override
   public void onTick() {
      SaturationOverlay.tick();
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.displayMode.is("Classic Widget")) {
         if (this.isHudSample() || this.isInGame() && mc.player != null) {
            int x = this.getHudX();
            int y = this.getHudY();
            float scale = this.getHudScale();
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-x, -y);
            float saturation = this.isHudSample() ? 12.5F : SaturationOverlay.saturation();
            int food = this.isHudSample() ? 20 : mc.player.getFoodData().getFoodLevel();
            int lineY = y;
            if (this.background.isEnabled()) {
               int height = 12;
               if (this.showBar.isEnabled()) {
                  height += 6;
               }

               this.drawHudPanel(graphics, x - 5, y - 4, 90, height + 6);
            }

            if (this.satText == null || saturation != this.satTextSaturation || food != this.satTextFood) {
               this.satTextSaturation = saturation;
               this.satTextFood = food;
               this.satText = String.format(Locale.ROOT, "Sat: %.1f/%d", saturation, food);
            }

            this.drawHudLabel(graphics, this.satText, x, lineY, this.getHudAppearance().textColor());
            if (this.showBar.isEnabled()) {
               lineY += 10;
               Theme.sliderTrack((bx, by, bw, bh, color) -> CubeOnUI.rect(graphics, bx, by, bw, bh, color), x, lineY, 80, 4, saturation / 20.0F);
            }

            graphics.pose().popMatrix();
         }
      }
   }

   @Override
   public int getHudWidth() {
      return 90;
   }

   @Override
   public int getHudHeight() {
      return this.showBar.isEnabled() ? 24 : 18;
   }
}
