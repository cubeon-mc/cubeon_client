package net.cubeonclient.hud.layout;

import net.cubeonclient.hud.gui.Fx;
public final class Scrollbar {
   public static final int CONTENT_PADDING = 10;
   public static final int GUTTER = 12;
   private boolean dragging;
   private double grabOffset;

   public void paint(Scrollbar.Painter painter, int x, int y, int width, int height, double maxScroll, double offset, double mouseX, double mouseY) {
      if (!(maxScroll <= 0.0) && height > 12 && width >= 20) {
         int trackX = x + width - 12;
         painter.fill(trackX, y + 6, 8, height - 12, Fx.alpha(Fx.BAR_BORDER, 112));
         int color = this.dragging
            ? Fx.alpha(Fx.GREEN_HOVER, 199)
            : (mouseX >= trackX - 4 && mouseX <= x + width && mouseY >= y && mouseY <= y + height ? Fx.alpha(Fx.GREEN_HOVER, 224) : Fx.alpha(Fx.GREEN, 199));
         painter.fill(trackX, thumbY(y, height, maxScroll, offset), 8, thumbHeight(height, maxScroll), color);
      }
   }

   public static int thumbHeight(int height, double maxScroll) {
      int track = Math.max(1, height - 12);
      return Math.min(track, Math.max(24, (int)(track * height / (height + maxScroll))));
   }

   public static int thumbY(int y, int height, double maxScroll, double offset) {
      return y + 6 + (maxScroll <= 0.0 ? 0 : (int)(Math.max(0.0, Math.min(maxScroll, offset)) / maxScroll * travel(height, maxScroll)));
   }

   private static int travel(int height, double maxScroll) {
      return Math.max(0, height - 12 - thumbHeight(height, maxScroll));
   }

   public static boolean hit(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= x + width - 20 && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public double press(double mouseY, int y, int height, double maxScroll, double offset) {
      int thumb = thumbY(y, height, maxScroll, offset);
      int size = thumbHeight(height, maxScroll);
      this.dragging = maxScroll > 0.0;
      this.grabOffset = mouseY >= thumb && mouseY <= thumb + size && maxScroll > 0.0
         ? mouseY - (y + 6 + offset / maxScroll * travel(height, maxScroll))
         : size / 2.0;
      return this.drag(mouseY, y, height, maxScroll);
   }

   public double drag(double mouseY, int y, int height, double maxScroll) {
      int travel = travel(height, maxScroll);
      return travel == 0 ? 0.0 : Math.max(0.0, Math.min(maxScroll, (mouseY - y - 6.0 - this.grabOffset) * maxScroll / travel));
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public boolean release() {
      boolean captured = this.dragging;
      this.dragging = false;
      return captured;
   }

   @FunctionalInterface
   public interface Painter {
      void fill(int var1, int var2, int var3, int var4, int var5);
   }
}
