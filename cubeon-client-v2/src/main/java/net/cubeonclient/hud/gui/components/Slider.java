package net.cubeonclient.hud.gui.components;

import java.util.function.Consumer;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.input.ValueEditor;
import net.cubeonclient.hud.layout.NumericSliderLayout;
import net.cubeonclient.hud.render.AnimationUtils;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class Slider extends UIComponent {
   private final int valueWidth;
   private final String label;
   private double value;
   private final double min;
   private final double max;
   private final double step;
   private final Consumer<Double> onChange;
   private boolean dragging = false;
   private float hoverProgress;
   private float handleScale = 1.0F;
   private long lastUpdate = System.currentTimeMillis();

   public Slider(int x, int y, int width, int height, String label, double value, double min, double max, double step, Consumer<Double> onChange) {
      super(x, y, width, height);
      this.label = label;
      this.value = value;
      this.min = min;
      this.max = max;
      this.step = step;
      this.onChange = onChange;
      this.valueEditor = ValueEditor.number(() -> this.value, min, max, step, next -> {
         this.value = next;
         if (onChange != null) {
            onChange.accept(next);
         }
      });
      Minecraft mc = Minecraft.getInstance();
      this.valueWidth = Math.max(this.uiTextWidth(mc, this.formatValue(min)), this.uiTextWidth(mc, this.formatValue(max)))
         + this.uiTextWidth(mc, this.formatValue(step));
      this.height = Math.max(32, Math.round(9.0F * CubeOnFonts.bodyScale()) + 10);
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.hovered = this.isHovered(mouseX, mouseY);
      long now = System.currentTimeMillis();
      float dt = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.hoverProgress = AnimationUtils.smoothDelta(this.hoverProgress, !this.hovered && !this.dragging ? 0.0F : 1.0F, 0.4F, dt * 60.0F);
      float targetScale = this.dragging ? 1.3F : (this.hovered ? 1.15F : 1.0F);
      this.handleScale = AnimationUtils.smoothDelta(this.handleScale, targetScale, 0.35F, dt * 60.0F);
      Minecraft mc = Minecraft.getInstance();
      if (this.hoverProgress > 0.01F) {
         int bgAlpha = (int)(15.0F * this.hoverProgress);
         CubeOnUI.squareRect(graphics, this.x, this.y, this.width, this.height, 4, CubeOnUI.withAlpha(Fx.BAR_BORDER, bgAlpha));
      }

      String displayLabel = this.fitText(mc, Theme.formatSettingName(this.label), this.width / 2 - 24);
      int labelColor = CubeOnUI.blend(-6052957, -1, this.hoverProgress);
      this.drawUiText(graphics, mc, displayLabel, this.x + 12, this.centeredTextY(mc, this.y, this.height), labelColor);
      int valueColor = this.dragging ? 0xFF46BA34 : -6052957;
      this.valueEditor.beginFrame();
      int valueX = this.x + this.width - Math.max(40, this.valueWidth) - 12;
      this.drawUiText(
         graphics,
         mc,
         this.valueEditor
            .display(
               valueX,
               this.y + 4,
               Math.max(40, this.valueWidth),
               this.height - 8,
               (rx, ry, rw, rh, c) -> CubeOnUI.rect(graphics, rx, ry, rw, rh, c),
               text -> this.uiTextWidth(mc, text)
            ),
         valueX,
         this.centeredTextY(mc, this.y, this.height),
         valueColor
      );
      int trackY = this.y + this.height / 2 - 3;
      int trackHeight = 6;
      int trackPadding = NumericSliderLayout.compactTrackX(this.width);
      int trackWidth = NumericSliderLayout.compactTrackWidth(this.width, this.valueWidth);
      int fillWidth = Theme.sliderTrack(
         (bx, by, bw, bh, color) -> CubeOnUI.rect(graphics, bx, by, bw, bh, color),
         this.x + trackPadding,
         trackY,
         trackWidth,
         trackHeight,
         (this.value - this.min) / (this.max - this.min)
      );
      int handleBaseSize = 10;
      int handleSize = (int)(handleBaseSize * this.handleScale);
      int handleX = this.x + trackPadding + fillWidth;
      int handleCenterY = trackY + trackHeight / 2;
      int handleColor = this.dragging ? 0xFF46BA34 : -1;
      CubeOnUI.rect(graphics, handleX - handleSize / 2, handleCenterY - handleSize / 2, handleSize, handleSize, handleColor);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      if (event.button() == 0 && this.valueEditor.click(event.x(), event.y())) {
         return true;
      } else if (super.mouseClicked(event, bl) && event.x() >= this.x + this.width / 2 && event.button() == 1) {
         this.dragging = true;
         this.updateValue(event.x());
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = false;
      return false;
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.dragging) {
         this.updateValue(event.x());
         return true;
      } else {
         return false;
      }
   }

   private void updateValue(double mouseX) {
      int trackPadding = NumericSliderLayout.compactTrackX(this.width);
      int trackWidth = NumericSliderLayout.compactTrackWidth(this.width, this.valueWidth);
      double percent = Math.max(0.0, Math.min(1.0, (mouseX - this.x - trackPadding) / trackWidth));
      double newValue = this.min + (this.max - this.min) * percent;
      newValue = Math.round(newValue / this.step) * this.step;
      this.value = Math.max(this.min, Math.min(this.max, newValue));
      if (this.onChange != null) {
         this.onChange.accept(this.value);
      }
   }

   public double getValue() {
      return this.value;
   }

   private String formatValue(double number) {
      return NumericSliderLayout.format(number, this.step);
   }

   public void setValue(double value) {
      this.value = Math.max(this.min, Math.min(this.max, value));
   }
}
