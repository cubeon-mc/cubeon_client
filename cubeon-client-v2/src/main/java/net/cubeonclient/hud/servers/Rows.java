package net.cubeonclient.hud.servers;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.ObjectSelectionList.Entry;

public final class Rows {
   private Rows() {
   }

   public static int top(AbstractSelectionList<?> list, int index) {
      return ((RowTops)list).cubeonclient$rowTop(index);
   }

   public static double scroll(AbstractSelectionList<?> list) {
      return list.scrollAmount();
   }

   public static void setScroll(AbstractSelectionList<?> list, double to) {
      list.setScrollAmount(to);
   }

   public static int maxScroll(AbstractSelectionList<?> list) {
      return list.maxScrollAmount();
   }

   public static void render(
      Entry<?> row, GuiGraphicsExtractor ctx, int index, int x, int y, int width, int height, int mouseX, int mouseY, boolean hovered, float tickDelta
   ) {
      int keptX = row.getX();
      int keptY = row.getY();
      int keptWidth = row.getWidth();
      int keptHeight = row.getHeight();
      row.setX(x - 2);
      row.setY(y - 2);
      row.setWidth(width + 4);
      row.setHeight(height + 4);

      try {
         row.extractContent(ctx, mouseX, mouseY, hovered, tickDelta);
      } finally {
         row.setX(keptX);
         row.setY(keptY);
         row.setWidth(keptWidth);
         row.setHeight(keptHeight);
      }
   }

   public static int contentWidth(AbstractSelectionList<?> list) {
      return list.getRowWidth() - 4;
   }

   public static int serverContentWidth() {
      return 301;
   }
}
