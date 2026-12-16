package net.cubeonclient.client.account;

import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.layout.MultiplayerHeader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MultiplayerAccountButton extends Button {
   public static volatile MultiplayerAccountButton.Painter painter;

   public MultiplayerAccountButton(Screen parent) {
      super(MultiplayerHeader.buttonX(parent.width), 6, 64, 20, Component.literal("Accounts"), button -> AccountSwitcher.open(parent), DEFAULT_NARRATION);
   }

   protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      MultiplayerAccountButton.Painter custom = painter;
      if (custom != null) {
         custom.paint(this, graphics, mouseX, mouseY);
      } else {
         CubeOnUI.button(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), false, this.isHoveredOrFocused());
         Font font = Minecraft.getInstance().font;
         graphics.text(
            font, this.getMessage(), this.getX() + (this.getWidth() - font.width(this.getMessage())) / 2, this.getY() + (this.getHeight() - 9) / 2, -1, false
         );
      }
   }

   public interface Painter {
      void paint(Button var1, GuiGraphicsExtractor var2, int var3, int var4);
   }
}
