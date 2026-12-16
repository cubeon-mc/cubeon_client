package net.cubeonclient.hud.gui.components;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.render.AnimationUtils;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

public class KeybindButton extends UIComponent {
   private final String label;
   private int keyCode;
   private int modifiers;
   private final BiConsumer<Integer, Integer> onChangeWithMods;
   private boolean listening = false;
   private float hoverProgress;
   private float pulseProgress;
   private long lastUpdate = System.currentTimeMillis();

   public KeybindButton(int x, int y, int width, int height, String label, int keyCode, Consumer<Integer> onChange) {
      this(x, y, width, height, label, keyCode, 0, (k, m) -> onChange.accept(k));
   }

   public KeybindButton(int x, int y, int width, int height, String label, int keyCode, int modifiers, BiConsumer<Integer, Integer> onChange) {
      super(x, y, width, height);
      this.label = label;
      this.keyCode = keyCode;
      this.modifiers = modifiers;
      this.onChangeWithMods = onChange;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.hovered = this.isHovered(mouseX, mouseY);
      long now = System.currentTimeMillis();
      float dt = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.hoverProgress = AnimationUtils.smoothDelta(this.hoverProgress, this.hovered ? 1.0F : 0.0F, 0.4F, dt * 60.0F);
      if (this.listening) {
         this.pulseProgress = (float)(Math.sin(now / 200.0) * 0.5 + 0.5);
      } else {
         this.pulseProgress = AnimationUtils.smoothDelta(this.pulseProgress, 0.0F, 0.5F, dt * 60.0F);
      }

      Minecraft mc = Minecraft.getInstance();
      if (this.hoverProgress > 0.01F && !this.listening) {
         int bgAlpha = (int)(15.0F * this.hoverProgress);
         CubeOnUI.squareRect(graphics, this.x, this.y, this.width, this.height, 4, CubeOnUI.withAlpha(Fx.BAR_BORDER, bgAlpha));
      }

      String displayLabel = this.fitText(mc, Theme.formatSettingName(this.label), this.width / 2 - 24);
      int labelColor = CubeOnUI.blend(-6052957, -1, this.hoverProgress);
      this.drawUiText(graphics, mc, displayLabel, this.x + 12, this.centeredTextY(mc, this.y, this.height), labelColor);
      int btnWidth = Math.min(this.width / 2, 180);
      int btnX = this.x + this.width - btnWidth - 12;
      int btnY = this.y + 2;
      int btnHeight = this.height - 4;
      CubeOnUI.button(graphics, btnX, btnY, btnWidth, btnHeight, this.listening, this.hovered);
      if (this.listening) {
         int glowAlpha = (int)(40.0F * this.pulseProgress);
         graphics.fill(btnX - 2, btnY - 2, btnX + btnWidth + 2, btnY, CubeOnUI.withAlpha(0xFF46BA34, glowAlpha));
         graphics.fill(btnX - 2, btnY + btnHeight, btnX + btnWidth + 2, btnY + btnHeight + 2, CubeOnUI.withAlpha(0xFF46BA34, glowAlpha));
      }

      int textColor;
      String keyText;
      if (this.listening) {
         keyText = "Press Key...";
         textColor = -1;
      } else if (this.keyCode == 0) {
         keyText = "Not Set";
         textColor = -7697782;
      } else {
         keyText = this.getKeyName();
         textColor = 0xFF46BA34;
      }

      keyText = this.fitText(mc, keyText, btnWidth - 12);
      int textX = btnX + (btnWidth - this.uiTextWidth(mc, keyText)) / 2;
      this.drawUiText(graphics, mc, keyText, textX, this.centeredTextY(mc, btnY, btnHeight), textColor);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      if (super.mouseClicked(event, bl)) {
         if (event.button() == 1) {
            this.listening = true;
         } else if (event.button() == 3) {
            this.keyCode = 0;
            this.modifiers = 0;
            this.listening = false;
            this.notifyChange();
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (!this.listening) {
         return false;
      }

      int keyCode = event.key();
      int mods = event.modifiers();
      if (keyCode == 41) {
         this.listening = false;
      } else {
         if (keyCode == 225 || keyCode == 229 || keyCode == 224 || keyCode == 228 || keyCode == 226 || keyCode == 230) {
            return true;
         }

         this.keyCode = keyCode;
         this.modifiers = 0;
         if ((mods & 3) != 0) {
            this.modifiers |= 3;
         }

         if ((mods & 192) != 0) {
            this.modifiers |= 192;
         }

         if ((mods & 768) != 0) {
            this.modifiers |= 768;
         }

         this.listening = false;
         this.notifyChange();
      }

      return true;
   }

   private void notifyChange() {
      if (this.onChangeWithMods != null) {
         this.onChangeWithMods.accept(this.keyCode, this.modifiers);
      }
   }

   private String getKeyName() {
      if (this.keyCode == 0) {
         return "None";
      }

      StringBuilder name = new StringBuilder();
      if ((this.modifiers & 192) != 0) {
         name.append("Ctrl+");
      }

      if ((this.modifiers & 768) != 0) {
         name.append("Alt+");
      }

      if ((this.modifiers & 3) != 0) {
         name.append("Shift+");
      }

      try {
         String keyName = Type.KEYBOARD.getOrCreate(this.keyCode).getDisplayName().getString();
         if (keyName.length() > 6 && name.length() > 0) {
            keyName = keyName.substring(0, 4) + "..";
         } else if (keyName.length() > 10) {
            keyName = keyName.substring(0, 8) + "..";
         }

         name.append(keyName);
      } catch (Exception e) {
         name.append("Key").append(this.keyCode);
      }

      return name.toString();
   }

   public boolean isListening() {
      return this.listening;
   }

   @Override
   public void closeOverlay() {
      this.listening = false;
   }
}
