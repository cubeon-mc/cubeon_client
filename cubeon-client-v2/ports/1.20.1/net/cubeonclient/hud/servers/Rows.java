package net.cubeonclient.hud.servers;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.ObjectSelectionList.Entry;

public final class Rows {
   private Rows() {
   }

   public static int top(AbstractSelectionList<?> list, int index) {
      return ((RowTops)list).cubeonclient$rowTop(index);
   }

   public static double scroll(AbstractSelectionList<?> list) {
      return list.getScrollAmount();
   }

   public static void setScroll(AbstractSelectionList<?> list, double to) {
      list.setScrollAmount(to);
   }

   public static int maxScroll(AbstractSelectionList<?> list) {
      return list.getMaxScroll();
   }

   public static void render(
      Entry<?> row, GuiGraphics ctx, int index, int x, int y, int width, int height, int mouseX, int mouseY, boolean hovered, float tickDelta
   ) {
      row.render(ctx,index,y,x,width,height,mouseX,mouseY,hovered,tickDelta);
   }

   public static int contentWidth(AbstractSelectionList<?> list) {
      return list.getRowWidth() - 4;
   }

   public static int serverContentWidth() {
      return 301;
   }
}
