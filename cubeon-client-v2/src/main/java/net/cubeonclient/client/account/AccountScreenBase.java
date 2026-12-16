package net.cubeonclient.client.account;

import java.util.List;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

abstract class AccountScreenBase extends Screen {
   protected AccountScreenBase(Component title) {
      super(title);
   }

   protected int accountRows() {
      return Math.max(1, Math.min(5, (this.height - 112) / 25));
   }

   protected int panelWidth() {
      return Math.min(334, this.width - 12);
   }

   protected int panelTop() {
      return (this.height - this.panelHeight()) / 2;
   }

   protected int panelHeight() {
      return this.accountRows() * 25 + 110;
   }

   protected String heading() {
      return "Minecraft Accounts";
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int x = (this.width - this.panelWidth()) / 2;
      int y = this.panelTop();
      graphics.fill(0, 0, this.width, this.height, 0xB80A0D0B);
      CubeOnUI.borderedSquareRect(graphics, x, y, this.panelWidth(), this.panelHeight(), 4, Fx.BAR, Fx.PANEL_BORDER);
      graphics.fill(x + 1, y + 32, x + this.panelWidth() - 1, y + 33, Fx.PANEL_BORDER);
      graphics.text(this.font, CubeOnFonts.strong(this.heading()), x + 10, y + 12, Fx.TEXT, false);
   }

   protected void closeButton() {
      this.accountButton(Component.literal("×"), button -> this.onClose(), (this.width + this.panelWidth()) / 2 - 32, this.panelTop() + 5, 22, 22);
   }

   protected Button accountButton(Component label, OnPress action, int x, int y, int w, int h) {
      return (Button)this.addRenderableWidget(new AccountButton(this, x, y, w, h, label, action));
   }

   void paintButton(GuiGraphicsExtractor graphics, Button button, int mouseX, int mouseY) {
      int x = button.getX();
      int y = button.getY();
      int w = button.getWidth();
      int h = button.getHeight();
      boolean hover = button.active && (button.isFocused() || Fx.in(mouseX, mouseY, x, y, w, h));
      String label = button.getMessage().getString();
      String current = Minecraft.getInstance().getUser().getName();
      boolean selected = label.equals(current) || label.equals(current + " (Local)");
      CubeOnUI.button(graphics, x, y, w, h, false, hover);
      if (selected) {
         graphics.fill(x + 1, y + 1, x + 3, y + h - 1, Fx.GREEN);
      }
      if (button.isFocused() && button.active) {
         graphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, Fx.GREEN);
      }

      List<FormattedCharSequence> lines = this.font.split(CubeOnFonts.body(label), Math.max(1, w - 16));
      int count = Math.min(lines.size(), Math.max(1, (h - 2) / 9));
      for (int line = 0; line < count; line++) {
         FormattedCharSequence text = lines.get(line);
         graphics.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - count * 9) / 2 + line * 9 + 1,
            !button.active && h != 24 ? Fx.MUTED : Fx.TEXT, false);
      }
   }
}
