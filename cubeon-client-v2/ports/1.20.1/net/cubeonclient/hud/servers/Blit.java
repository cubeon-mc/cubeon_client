package net.cubeonclient.hud.servers;


import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class Blit {


   private Blit() {
   }

   public static void draw(
      GuiGraphics ctx,
      ResourceLocation texture,
      int x,
      int y,
      float u,
      float v,
      int width,
      int height,
      int regionWidth,
      int regionHeight,
      int textureWidth,
      int textureHeight
   ) {
      net.cubeonclient.hud.port.ClassicDraw.blit(ctx, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
   }

   public static void draw(
      GuiGraphics ctx,
      ResourceLocation texture,
      int x,
      int y,
      float u,
      float v,
      int width,
      int height,
      int regionWidth,
      int regionHeight,
      int textureWidth,
      int textureHeight,
      int colour
   ) {
      net.cubeonclient.hud.port.ClassicDraw.blit(ctx, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, colour);
   }

   public static void sprite(GuiGraphics ctx, ResourceLocation sprite, int x, int y, int width, int height) {
      net.cubeonclient.hud.port.ClassicDraw.sprite(ctx, sprite, x, y, width, height);
   }
}
