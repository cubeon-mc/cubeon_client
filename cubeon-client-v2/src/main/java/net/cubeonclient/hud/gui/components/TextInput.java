package net.cubeonclient.hud.gui.components;

import java.util.function.Consumer;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

public class TextInput extends UIComponent {
   private static final int MAX_LENGTH = 160;
   private final String label;
   private final Consumer<String> onChange;
   private String value;
   private boolean focused;

   public TextInput(int x, int y, int width, int height, String label, String value, Consumer<String> onChange) {
      super(x, y, width, height);
      this.label = label;
      this.value = value == null ? "" : value;
      this.onChange = onChange;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.hovered = this.isHovered(mouseX, mouseY);
      Minecraft mc = Minecraft.getInstance();
      String displayLabel = this.fitText(mc, Theme.formatSettingName(this.label), this.width / 2 - 24);
      this.drawUiText(graphics, mc, displayLabel, this.x + 12, this.centeredTextY(mc, this.y, this.height), !this.hovered && !this.focused ? -6052957 : -1);
      int inputWidth = Math.min(260, this.width / 2);
      int inputX = this.x + this.width - inputWidth - 12;
      int inputY = this.y + 2;
      int inputHeight = this.height - 4;
      Fx.box(graphics, inputX, inputY, inputWidth, inputHeight, 7,
            this.focused ? Fx.BAR_BORDER : Fx.CHIP, this.focused ? 0xFF46BA34 : Fx.CARD_BORDER);
      String visibleValue = this.fitFromEnd(mc, this.value, inputWidth - 18);
      if (this.focused && System.currentTimeMillis() / 500L % 2L == 0L) {
         visibleValue = visibleValue + "|";
      }

      this.drawUiText(
         graphics, mc, visibleValue, inputX + 8, this.centeredTextY(mc, inputY, inputHeight), this.value.isEmpty() && !this.focused ? -7697782 : -1
      );
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      this.setFocused(event.button() == 1 && this.isHovered(event.x(), event.y()));
      return this.focused;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (!this.focused) {
         return false;
      }

      if (event.key() == 41 || event.key() == 40 || event.key() == 88) {
         this.setFocused(false);
         return true;
      }

      if (event.key() == 42) {
         if (!this.value.isEmpty()) {
            this.value = this.value.substring(0, this.value.length() - 1);
            this.notifyChange();
         }

         return true;
      } else {
         return true;
      }
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (!this.focused) {
         return false;
      }

      int codepoint = event.codepoint();
      if (codepoint >= 32 && !Character.isISOControl(codepoint) && this.value.length() < 160) {
         this.value = this.value + Character.toString(codepoint);
         this.notifyChange();
      }

      return true;
   }

   private String fitFromEnd(Minecraft mc, String text, int maxWidth) {
      String result = text;

      while (!result.isEmpty() && this.uiTextWidth(mc, result) > maxWidth) {
         result = result.substring(1);
      }

      return result;
   }

   private void notifyChange() {
      if (this.onChange != null) {
         this.onChange.accept(this.value);
      }
   }

   private void setFocused(boolean focused) {
      if (this.focused != focused) {
         this.focused = focused;
         Minecraft.getInstance().textInputManager().onTextInputFocusChange(this, focused);
      }
   }

   public boolean isFocused() {
      return this.focused;
   }

   @Override
   public void closeOverlay() {
      this.setFocused(false);
   }
}
