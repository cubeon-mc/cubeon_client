package net.cubeonclient.hud.discover;

import com.mojang.blaze3d.Blaze3D;
import java.net.URI;
import net.cubeonclient.hud.gui.Fx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class DiscoverWebsiteButton extends Button {
   static final URI SITE = URI.create("https://mc-servers.gg/server-owners");
   private static final String ASK = "Own a server?";
   private static final String LABEL = "List it here for free";
   private static final int HEIGHT = 60;
   private static final int RADIUS = 14;
   private static final int PAD = 14;
   private static final float PLUS = 26.0F;
   private static final int PLUS_GAP = 10;
   private static final float ASK_TEXT = 14.0F;
   private static final float TEXT = 18.0F;
   private static final float ASK_MIDDLE = 20.0F;
   private static final float LABEL_MIDDLE = 39.0F;
   private static final int ARROW_GAP = 12;
   private static final float ARROW = 20.0F;

   DiscoverWebsiteButton() {
      super(0, 0, 80, 20, Component.literal("Own a server? List it here for free"), button -> Blaze3D.openUri(SITE), DEFAULT_NARRATION);
   }

   protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      g.pose().pushMatrix();
      g.pose().scale(0.33333334F, 0.33333334F);
      Fx.sync(g);
      int words = Math.max(Fx.textW("Own a server?", 14.0F, false), Fx.textW("List it here for free", 18.0F, true));
      int w = 14 + Math.round(26.0F) + 10 + words + 12 + Math.round(20.0F) + 14;
      int guiWidth = (w + 2) / 3;
      if (this.getWidth() != guiWidth) {
         this.setWidth(guiWidth);
      }

      int x = this.getX() * 3;
      int y = this.getY() * 3;
      int drawn = guiWidth * 3;
      float middle = y + 30.0F;
      int textX = x + 14 + Math.round(26.0F) + 10;
      Fx.titlePlate(g, x, y, drawn, 60, 14, Fx.anim("discover-website", this.isHoveredOrFocused(), 120));
      Fx.icon(g, "\ue145", x + 14 + 13.0F, middle, 26.0F, -1);
      Fx.text(g, "Own a server?", textX, y + 20.0F, 14.0F, false, -2236963);
      Fx.text(g, "List it here for free", textX, y + 39.0F, 18.0F, true, -1);
      Fx.icon(g, "\uf8ce", x + drawn - 14 - 10.0F, middle, 20.0F, -6052957);
      g.pose().popMatrix();
   }
}
