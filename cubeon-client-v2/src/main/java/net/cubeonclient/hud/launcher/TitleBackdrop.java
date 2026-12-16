package net.cubeonclient.hud.launcher;

import net.cubeonclient.hud.background.CustomBackground;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

public final class TitleBackdrop {
   public static final int ART_WIDTH = 960;
   public static final int ART_HEIGHT = 540;
   private static final int VEIL = 0x7D0A0D0B;

   private TitleBackdrop() {
   }

   public static void renderCover(GuiGraphicsExtractor g, int dim) {
      int width = DisplaySpace.width();
      int height = DisplaySpace.height();
      if (width <= 0 || height <= 0 || CustomBackground.render(g, width, height, dim)) {
         return;
      }

      DisplaySpace.push(g);
      art(g, 0, 0, width, height, 0xFFFFFFFF);
      g.fill(0, 0, width, height, VEIL);
      if (dim >>> 24 != 0) {
         g.fill(0, 0, width, height, dim);
      }
      DisplaySpace.pop(g);
   }

   public static void art(GuiGraphicsExtractor g, int x, int y, int width, int height, int tint) {
      if (width <= 0 || height <= 0) {
         return;
      }

      float scale = Math.max((float)width / ART_WIDTH, (float)height / ART_HEIGHT);
      int sourceW = Math.min(ART_WIDTH, Math.round(width / scale));
      int sourceH = Math.min(ART_HEIGHT, Math.round(height / scale));
      g.blit(RenderPipelines.GUI_TEXTURED, Fx.VERSION_ART, x, y,
         (ART_WIDTH - sourceW) / 2.0F, (ART_HEIGHT - sourceH) / 2.0F,
         width, height, sourceW, sourceH, ART_WIDTH, ART_HEIGHT, tint);
   }

   public static void renderBehindMenu(GuiGraphicsExtractor g) {
      if (Minecraft.getInstance().level == null) {
         renderCover(g, 0x430A0D0B);
      }
   }
}
