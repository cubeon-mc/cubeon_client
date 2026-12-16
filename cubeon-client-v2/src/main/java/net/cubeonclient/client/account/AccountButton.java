package net.cubeonclient.client.account;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

final class AccountButton extends Button {
   private final AccountScreenBase screen;

   AccountButton(AccountScreenBase screen, int x, int y, int width, int height, Component label, OnPress action) {
      super(x, y, width, height, label, action, DEFAULT_NARRATION);
      this.screen = screen;
   }

   protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      this.screen.paintButton(graphics, this, mouseX, mouseY);
   }
}
