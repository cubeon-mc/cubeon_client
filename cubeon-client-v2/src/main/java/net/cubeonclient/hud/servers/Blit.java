package net.cubeonclient.hud.servers;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class Blit {
   private static final RenderPipeline GUI = RenderPipelines.GUI_TEXTURED;

   private Blit() {
   }

   public static void draw(
      GuiGraphicsExtractor ctx,
      Identifier texture,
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
      ctx.blit(GUI, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
   }

   public static void draw(
      GuiGraphicsExtractor ctx,
      Identifier texture,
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
      ctx.blit(GUI, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, colour);
   }

   public static void sprite(GuiGraphicsExtractor ctx, Identifier sprite, int x, int y, int width, int height) {
      ctx.blitSprite(GUI, sprite, x, y, width, height);
   }
}
