package net.cubeonclient.hud.discover;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class DiscoverButton extends Button {
   static final int WIDTH = 100;
   static final int HEIGHT = 20;
   private static final Identifier PLAIN = Identifier.withDefaultNamespace("widget/button");
   private static final Identifier HOT = Identifier.withDefaultNamespace("widget/button_highlighted");
   private static final Identifier OFF = Identifier.withDefaultNamespace("widget/button_disabled");
   private static final int LABEL = -1;
   private static final int LABEL_OFF = -6250336;
   private float size = 1.0F;

   DiscoverButton(Component label, OnPress press) {
      super(0, 0, 100, 20, label, press, DEFAULT_NARRATION);
   }

   void size(float times) {
      this.size = times;
      this.setSize(Math.round(100.0F * times), Math.round(20.0F * times));
   }

   protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(this.getX(), this.getY());
      graphics.pose().scale(this.size, this.size);
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, !this.active ? OFF : (this.isHoveredOrFocused() ? HOT : PLAIN), 0, 0, 100, 20);
      graphics.centeredText(Minecraft.getInstance().font, this.getMessage(), 50, 6, this.active ? -1 : -6250336);
      graphics.pose().popMatrix();
   }
}
