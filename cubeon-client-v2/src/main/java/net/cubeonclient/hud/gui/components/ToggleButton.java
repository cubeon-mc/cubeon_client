package net.cubeonclient.hud.gui.components;

import java.util.function.Consumer;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.render.AnimationUtils;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class ToggleButton extends UIComponent {
   private boolean enabled;
   private final Consumer<Boolean> onChange;
   private final String label;
   private float toggleProgress;
   private float hoverProgress;
   private long lastUpdate = System.currentTimeMillis();

   public ToggleButton(int x, int y, int width, int height, String label, boolean initialState, Consumer<Boolean> onChange) {
      super(x, y, width, height);
      this.label = label;
      this.enabled = initialState;
      this.onChange = onChange;
      this.toggleProgress = initialState ? 1.0F : 0.0F;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.hovered = this.isHovered(mouseX, mouseY);
      long now = System.currentTimeMillis();
      float dt = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.toggleProgress = AnimationUtils.smoothDelta(this.toggleProgress, this.enabled ? 1.0F : 0.0F, 0.3F, dt * 60.0F);
      this.hoverProgress = AnimationUtils.smoothDelta(this.hoverProgress, this.hovered ? 1.0F : 0.0F, 0.4F, dt * 60.0F);
      Minecraft mc = Minecraft.getInstance();
      if (this.hoverProgress > 0.01F) {
         int bgAlpha = (int)(20.0F * this.hoverProgress);
         CubeOnUI.squareRect(graphics, this.x, this.y, this.width, this.height, 4, CubeOnUI.withAlpha(Fx.BAR_BORDER, bgAlpha));
      }

      String displayLabel = this.fitText(mc, Theme.formatSettingName(this.label), this.width / 2 - 24);
      int labelColor = CubeOnUI.blend(-6052957, -1, this.hoverProgress);
      this.drawUiText(graphics, mc, displayLabel, this.x + 12, this.centeredTextY(mc, this.y, this.height), labelColor);
      int toggleWidth = 36;
      int toggleHeight = 18;
      int toggleX = this.x + this.width - toggleWidth - 12;
      int toggleY = this.y + (this.height - toggleHeight) / 2;
      int trackColor = CubeOnUI.blend(Fx.CHIP, Fx.ACCENT_BUTTON, this.toggleProgress);
      CubeOnUI.rect(graphics, toggleX, toggleY, toggleWidth, toggleHeight, trackColor);
      int handlePadding = 3;
      int handleWidth = 12;
      int handleX = toggleX + handlePadding + (int)((toggleWidth - handleWidth - handlePadding * 2) * this.toggleProgress);
      int handleY = toggleY + handlePadding;
      int handleHeight = toggleHeight - handlePadding * 2;
      int handleColor = this.enabled ? -1 : -6052957;
      CubeOnUI.rect(graphics, handleX, handleY, handleWidth, handleHeight, handleColor);
      String status = this.enabled ? "ON" : "OFF";
      int statusColor = this.enabled ? -1 : -6052957;
      int statusX = toggleX - this.uiTextWidth(mc, status) - 8;
      this.drawUiText(graphics, mc, status, statusX, this.centeredTextY(mc, this.y, this.height), statusColor);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      if (super.mouseClicked(event, bl) && event.button() == 1) {
         this.enabled = !this.enabled;
         if (this.onChange != null) {
            this.onChange.accept(this.enabled);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }
}
