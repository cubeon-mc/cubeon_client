package net.cubeonclient.hud.servers;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Gui {
   private Gui() {
   }

   public static void push(GuiGraphicsExtractor ctx) {
      ctx.pose().pushMatrix();
   }

   public static void pop(GuiGraphicsExtractor ctx) {
      ctx.pose().popMatrix();
   }

   public static void move(GuiGraphicsExtractor ctx, float x, float y) {
      ctx.pose().translate(x, y);
   }

   public static void lift(GuiGraphicsExtractor ctx, float z) {
   }

   public static void scale(GuiGraphicsExtractor ctx, float x, float y) {
      ctx.pose().scale(x, y);
   }

   public static void spin(GuiGraphicsExtractor ctx, float degrees) {
      ctx.pose().rotate((float)Math.toRadians(degrees));
   }
}
