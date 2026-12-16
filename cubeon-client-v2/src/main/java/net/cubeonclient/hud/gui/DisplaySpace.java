package net.cubeonclient.hud.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class DisplaySpace {
   private DisplaySpace() {
   }

   public static int width() {
      Window window = Minecraft.getInstance().getWindow();
      return Math.max(1, Math.round(window.getWidth() / renderScale()));
   }

   public static int height() {
      Window window = Minecraft.getInstance().getWindow();
      return Math.max(1, Math.round(window.getHeight() / renderScale()));
   }

   public static int mouseX(double guiMouseX) {
      return (int)Math.round(guiMouseX * guiScale() / renderScale());
   }

   public static int mouseY(double guiMouseY) {
      return (int)Math.round(guiMouseY * guiScale() / renderScale());
   }

   public static int mouseDelta(double guiDelta) {
      return (int)Math.round(guiDelta * guiScale() / renderScale());
   }

   public static void push(GuiGraphicsExtractor graphics) {
      float invScale = renderScale() / guiScale();
      graphics.pose().pushMatrix();
      graphics.pose().scale(invScale, invScale);
   }

   public static void pop(GuiGraphicsExtractor graphics) {
      graphics.pose().popMatrix();
   }

   public static float nativeTextCompensationScale() {
      return guiScale() / renderScale();
   }

   public static void enableScissor(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2) {
      graphics.enableScissor(x1, y1, x2, y2);
   }

   public static void disableScissor(GuiGraphicsExtractor graphics) {
      graphics.disableScissor();
   }

   public static Identifier texture(Identifier highDensityTexture) {
      Window window = Minecraft.getInstance().getWindow();
      float drawn = Math.min(Math.max(1, window.getWidth()) / 1920.0F, Math.max(1, window.getHeight()) / 1080.0F) * Fx.menuZoom();
      if (drawn > 1.01F) {
         return highDensityTexture;
      }

      String path = highDensityTexture.getPath();
      int extension = path.lastIndexOf(46);
      String standardDensityPath = extension >= 0 ? path.substring(0, extension) + "_1x" + path.substring(extension) : path + "_1x";
      return Identifier.fromNamespaceAndPath(highDensityTexture.getNamespace(), standardDensityPath);
   }

   private static float guiScale() {
      Window window = Minecraft.getInstance().getWindow();
      return Math.max(1.0F, window.getGuiScale());
   }

   public static float pixelScale() {
      return renderScale();
   }

   private static float renderScale() {
      Window window = Minecraft.getInstance().getWindow();
      float scaleX = Math.max(1, window.getWidth()) / 1920.0F;
      float scaleY = Math.max(1, window.getHeight()) / 1080.0F;
      float continuousScale = Math.min(scaleX, scaleY);
      return Math.max(1.0F, Math.round(continuousScale));
   }
}
