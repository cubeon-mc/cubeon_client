package net.cubeonclient.hud.modules.impl.render;

import com.google.gson.JsonObject;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Crosshair extends Module implements WorldPreview {
   private static final int GAME_ARM = 4;
   private static final int GAME_PICTURE = 15;
   private final ModeSetting style = this.register(new ModeSetting("style", "Crosshair style", "cross", new String[]{"cross", "dot", "circle", "square"}));
   private final NumberSetting size = this.register(new Crosshair.SizeSetting("size", "Crosshair size", 6.0, 1.0, 30.0, 1.0));
   private final NumberSetting thickness = this.register(new Crosshair.SizeSetting("thickness", "Line thickness", 1.0, 0.5, 10.0, 0.5));
   private final NumberSetting gap = this.register(new Crosshair.SizeSetting("gap", "Center gap", 2.0, 0.0, 15.0, 1.0));
   private final ColorSetting color = this.register(new ColorSetting("color", "Crosshair color", 255, 255, 255));
   private final BooleanSetting gameSize = this.register(
      new BooleanSetting("game_size", "Draw the crosshair as large as the game's own, whatever the GUI scale", true)
   );
   private boolean olderFile;

   public Crosshair() {
      super("Crosshair", "Custom crosshair replacement", Category.RENDER);
      this.gameSize.setDisplayName("Same size as the game");
      this.size.visibleWhen(() -> !this.gameSize.getValue());
      this.thickness.visibleWhen(() -> !this.gameSize.getValue());
      this.gap.visibleWhen(() -> !this.gameSize.getValue() && this.style.is("cross"));
   }

   private void sizeSet(boolean changed) {
      if (this.gameSize != null && (changed || this.olderFile)) {
         this.olderFile = false;
         this.gameSize.setValue(false);
      }
   }

   public void startedWith(JsonObject root) {
      try {
         JsonObject saved = root.getAsJsonObject("Crosshair");
         JsonObject settings = saved == null ? null : saved.getAsJsonObject("settings");
         this.olderFile = settings != null && settings.has("size") && !settings.has("game_size");
      } catch (Exception e) {
         this.olderFile = false;
      }
   }

   public void drawInPlace(GuiGraphicsExtractor graphics, int centerX, int centerY) {
      this.drawInPlace(graphics, centerX, centerY, this.shownColor());
   }

   private int shownColor() {
      int crosshairColor = this.color.getRGB();
      if (crosshairColor >>> 24 == 0) {
         crosshairColor |= -16777216;
      }

      return crosshairColor;
   }

   @Override
   public boolean previewsRealSize() {
      return true;
   }

   @Override
   public boolean previewNeedsFirstPerson() {
      return false;
   }

   @Override
   public void previewOverlay(GuiGraphicsExtractor graphics) {
      this.drawInPlace(graphics, (graphics.guiWidth() - 15) / 2 + 7, (graphics.guiHeight() - 15) / 2 + 7, HudStack.faded(this.shownColor()));
   }

   private void drawInPlace(GuiGraphicsExtractor graphics, int centerX, int centerY, int crosshairColor) {
      if (this.gameSize.getValue()) {
         this.draw(graphics, centerX, centerY, 4, 1, 0, crosshairColor);
      } else {
         DisplaySpace.push(graphics);

         try {
            this.draw(
               graphics,
               DisplaySpace.width() / 2,
               DisplaySpace.height() / 2,
               this.size.getIntValue(),
               Math.max(1, Math.round(this.thickness.getValue().floatValue())),
               this.gap.getIntValue(),
               crosshairColor
            );
         } finally {
            DisplaySpace.pop(graphics);
         }
      }
   }

   private void draw(GuiGraphicsExtractor graphics, int centerX, int centerY, int sizeVal, int thick, int gapVal, int crosshairColor) {
      int even = thick % 2 == 0 ? 1 : 0;
      int lineX = centerX - thick / 2;
      int lineY = centerY - thick / 2;
      boolean seeThrough = crosshairColor >>> 24 != 255;
      switch ((String)this.style.getValue()) {
         case "cross":
            if (seeThrough) {
               drawCrossOnce(graphics, centerX, centerY, sizeVal, thick, gapVal, crosshairColor);
            } else {
               graphics.fill(lineX, centerY - even - gapVal - sizeVal, lineX + thick, centerY - even - gapVal, crosshairColor);
               graphics.fill(lineX, centerY + 1 + gapVal, lineX + thick, centerY + 1 + gapVal + sizeVal, crosshairColor);
               graphics.fill(centerX - even - gapVal - sizeVal, lineY, centerX - even - gapVal, lineY + thick, crosshairColor);
               graphics.fill(centerX + 1 + gapVal, lineY, centerX + 1 + gapVal + sizeVal, lineY + thick, crosshairColor);
               if (gapVal == 0) {
                  graphics.fill(lineX, lineY, lineX + thick, lineY + thick, crosshairColor);
               }
            }
            break;
         case "dot":
            graphics.fill(lineX, lineY, lineX + thick, lineY + thick, crosshairColor);
            break;
         case "circle":
            this.drawRing(graphics, centerX, centerY, sizeVal, thick, crosshairColor);
            break;
         case "square":
            int squareThick = Math.min(thick, Math.max(1, sizeVal));
            graphics.fill(centerX - sizeVal, centerY - sizeVal, centerX + sizeVal, centerY - sizeVal + squareThick, crosshairColor);
            graphics.fill(centerX - sizeVal, centerY + sizeVal - squareThick, centerX + sizeVal, centerY + sizeVal, crosshairColor);
            if (seeThrough) {
               fillOnce(
                  graphics,
                  centerX - sizeVal,
                  centerY - sizeVal + squareThick,
                  centerX - sizeVal + squareThick,
                  centerY + sizeVal - squareThick,
                  crosshairColor
               );
               fillOnce(
                  graphics,
                  centerX + sizeVal - squareThick,
                  centerY - sizeVal + squareThick,
                  centerX + sizeVal,
                  centerY + sizeVal - squareThick,
                  crosshairColor
               );
            } else {
               graphics.fill(centerX - sizeVal, centerY - sizeVal, centerX - sizeVal + squareThick, centerY + sizeVal, crosshairColor);
               graphics.fill(centerX + sizeVal - squareThick, centerY - sizeVal, centerX + sizeVal, centerY + sizeVal, crosshairColor);
            }
      }
   }

   private static void drawCrossOnce(GuiGraphicsExtractor graphics, int centerX, int centerY, int sizeVal, int thick, int gapVal, int color) {
      int even = thick % 2 == 0 ? 1 : 0;
      int barLeft = centerX - thick / 2;
      int barRight = barLeft + thick;
      int barTop = centerY - thick / 2;
      int barBottom = barTop + thick;
      int topStart = centerY - even - gapVal - sizeVal;
      int topEnd = centerY - even - gapVal;
      int bottomStart = centerY + 1 + gapVal;
      int bottomEnd = bottomStart + sizeVal;
      int leftStart = centerX - even - gapVal - sizeVal;
      int leftEnd = centerX - even - gapVal;
      int rightStart = centerX + 1 + gapVal;
      int rightEnd = rightStart + sizeVal;
      if (gapVal == 0) {
         fillOnce(graphics, barLeft, Math.min(topStart, barTop), barRight, Math.max(bottomEnd, barBottom), color);
      } else {
         fillOnce(graphics, barLeft, topStart, barRight, topEnd, color);
         fillOnce(graphics, barLeft, bottomStart, barRight, bottomEnd, color);
      }

      fillOnce(graphics, leftStart, barTop, Math.min(leftEnd, barLeft), barBottom, color);
      fillOnce(graphics, Math.max(rightStart, barRight), barTop, rightEnd, barBottom, color);
      if (gapVal != 0) {
         int innerLeft = Math.max(leftStart, barLeft);
         int innerRight = Math.min(rightEnd, barRight);
         int aboveEnd = Math.min(barBottom, topStart);
         int betweenStart = Math.max(barTop, topEnd);
         int betweenEnd = Math.min(barBottom, bottomStart);
         int belowStart = Math.max(barTop, bottomEnd);
         fillOnce(graphics, innerLeft, barTop, leftEnd, aboveEnd, color);
         fillOnce(graphics, rightStart, barTop, innerRight, aboveEnd, color);
         fillOnce(graphics, innerLeft, betweenStart, leftEnd, betweenEnd, color);
         fillOnce(graphics, rightStart, betweenStart, innerRight, betweenEnd, color);
         fillOnce(graphics, innerLeft, belowStart, leftEnd, barBottom, color);
         fillOnce(graphics, rightStart, belowStart, innerRight, barBottom, color);
      }
   }

   private static void fillOnce(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
      if (x1 < x2 && y1 < y2) {
         graphics.fill(x1, y1, x2, y2, color);
      }
   }

   private void drawRing(GuiGraphicsExtractor graphics, int centerX, int centerY, int radius, int thick, int color) {
      double outer = radius + 0.5;
      double inner = Math.max(0.0, outer - thick);

      for (int dy = -radius; dy <= radius; dy++) {
         double outerSq = outer * outer - dy * dy;
         if (!(outerSq < 0.0)) {
            int reach = (int)Math.floor(Math.sqrt(outerSq));
            double innerSq = inner * inner - dy * dy;
            int hole = innerSq <= 0.0 ? 0 : (int)Math.ceil(Math.sqrt(innerSq));
            int y = centerY + dy;
            if (hole <= 0) {
               graphics.fill(centerX - reach, y, centerX + reach + 1, y + 1, color);
            } else if (hole <= reach) {
               graphics.fill(centerX - reach, y, centerX - hole + 1, y + 1, color);
               graphics.fill(centerX + hole, y, centerX + reach + 1, y + 1, color);
            }
         }
      }
   }

   private final class SizeSetting extends NumberSetting {
      SizeSetting(String name, String description, double value, double min, double max, double step) {
         super(name, description, value, min, max, step);
      }

      @Override
      public void setValue(Double value) {
         Double before = this.getValue();
         super.setValue(value);
         Crosshair.this.sizeSet(before != null && !before.equals(this.getValue()));
      }
   }
}
