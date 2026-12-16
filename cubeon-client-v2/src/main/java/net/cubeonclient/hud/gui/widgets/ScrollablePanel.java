package net.cubeonclient.hud.gui.widgets;

import java.util.ArrayList;
import java.util.List;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.layout.Scrollbar;
import net.cubeonclient.hud.render.AnimationUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class ScrollablePanel {
   private int x;
   private int y;
   private final int width;
   private final int height;
   private double scrollOffset = 0.0;
   private double targetScrollOffset = 0.0;
   private double maxScroll = 0.0;
   private final List<ModuleCard> cards = new ArrayList<>();
   private int columns = 4;
   private int cardWidth = 270;
   private int cardHeight = 190;
   private int cardSpacing = 14;
   private static final int COMPACT_CARD_SPACING = 8;
   private static final int THREE_COLUMN_SPACING = 12;
   private static final int FOUR_COLUMN_SPACING = 18;
   private static final int PADDING = 10;
   private static final int SCROLLBAR_SPACE = 12;
   private static final int COMPACT_CARD_WIDTH = 170;
   private static final int PREFERRED_CARD_WIDTH = 236;
   private static final int MAX_CARD_WIDTH = 280;
   private static final int MIN_CARD_HEIGHT = 186;
   private final Scrollbar scrollbar = new Scrollbar();
   private long lastUpdate = System.currentTimeMillis();

   public ScrollablePanel(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.calculateGrid();
   }

   private void calculateGrid() {
      int availableWidth = Math.max(1, this.width - 20 - 12);
      if (availableWidth >= 704) {
         this.columns = 4;
      } else if (availableWidth >= 526) {
         this.columns = 3;
      } else if (availableWidth >= 348) {
         this.columns = 2;
      } else {
         this.columns = 1;
      }

      boolean hasPreferredFourColumnWidth = availableWidth >= 998;
      this.cardSpacing = this.columns >= 4 ? (hasPreferredFourColumnWidth ? 18 : 8) : (this.columns > 1 ? 12 : 0);
      int availableForCards = availableWidth - this.cardSpacing * Math.max(0, this.columns - 1);
      this.cardWidth = Math.max(170, Math.min(280, availableForCards / this.columns));
      this.cardHeight = 186;
      this.updateMaxScroll();
   }

   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.clampScroll();
      this.scrollOffset = AnimationUtils.smoothDelta((float)this.scrollOffset, (float)this.targetScrollOffset, 0.3F, delta * 60.0F);
      this.scrollOffset = Math.max(0.0, Math.min(this.maxScroll, this.scrollOffset));
      DisplaySpace.enableScissor(graphics, this.x, this.y, this.x + this.width, this.y + this.height);
      int startX = this.getGridStartX();
      int startY = this.y + 10 - (int)this.scrollOffset;

      for (int i = 0; i < this.cards.size(); i++) {
         int col = i % this.columns;
         int row = i / this.columns;
         int cardX = startX + col * (this.cardWidth + this.cardSpacing);
         int cardY = startY + row * (this.cardHeight + this.cardSpacing);
         ModuleCard card = this.cards.get(i);
         card.setX(cardX);
         card.setY(cardY);
         card.setSize(this.cardWidth, this.cardHeight);
         if (this.isCardVisible(cardY)) {
            card.render(graphics, mouseX, mouseY);
         }
      }

      DisplaySpace.disableScissor(graphics);
      if (this.maxScroll > 0.0) {
         this.renderScrollbar(graphics, mouseX, mouseY);
      }
   }

   private void renderScrollbar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      this.scrollbar
         .paint(
            (rx, ry, rw, rh, color) -> graphics.fill(rx, ry, rx + rw, ry + rh, color),
            this.x,
            this.y,
            this.width,
            this.height,
            this.maxScroll,
            this.scrollOffset,
            mouseX,
            mouseY
         );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      double mouseX = event.x();
      double mouseY = event.y();
      if (!(mouseX < this.x) && !(mouseX > this.x + this.width) && !(mouseY < this.y) && !(mouseY > this.y + this.height)) {
         if (event.button() == 1 && this.maxScroll > 0.0 && Scrollbar.hit(mouseX, mouseY, this.x, this.y, this.width, this.height)) {
            this.setScrollOffset(this.scrollbar.press(mouseY, this.y, this.height, this.maxScroll, this.scrollOffset));
            return true;
         }

         for (ModuleCard card : this.cards) {
            if (this.isCardVisible(card.getY()) && card.mouseClicked(event, bl)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      return event.button() == 1 && this.scrollbar.release();
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (event.button() == 1 && this.scrollbar.isDragging() && this.maxScroll > 0.0) {
         this.setScrollOffset(this.scrollbar.drag(event.y(), this.y, this.height, this.maxScroll));
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizAmount, double vertAmount) {
      if (!(mouseX < this.x) && !(mouseX > this.x + this.width) && !(mouseY < this.y) && !(mouseY > this.y + this.height)) {
         this.targetScrollOffset = Math.max(0.0, Math.min(this.maxScroll, this.targetScrollOffset - vertAmount * 34.0));
         return true;
      } else {
         return false;
      }
   }

   public void setCards(List<ModuleCard> cards) {
      this.scrollbar.release();
      this.cards.clear();
      this.cards.addAll(cards);
      this.calculateGrid();
      if (this.targetScrollOffset > this.maxScroll) {
         this.targetScrollOffset = this.maxScroll;
         this.scrollOffset = this.maxScroll;
      }
   }

   public void clearCards() {
      this.cards.clear();
      this.scrollOffset = 0.0;
      this.targetScrollOffset = 0.0;
      this.maxScroll = 0.0;
   }

   private void updateMaxScroll() {
      int rows = this.cards.isEmpty() ? 0 : (int)Math.ceil((double)this.cards.size() / this.columns);
      int totalHeight = rows == 0 ? 0 : 20 + rows * this.cardHeight + (rows - 1) * this.cardSpacing;
      this.maxScroll = Math.max(0, totalHeight - this.height);
      this.clampScroll();
   }

   private void clampScroll() {
      this.targetScrollOffset = Math.max(0.0, Math.min(this.maxScroll, this.targetScrollOffset));
      this.scrollOffset = Math.max(0.0, Math.min(this.maxScroll, this.scrollOffset));
   }

   private boolean isCardVisible(int cardY) {
      return cardY + this.cardHeight > this.y && cardY < this.y + this.height;
   }

   private int getGridStartX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public void setY(int y) {
      this.y = y;
   }

   public double getScrollOffset() {
      return this.targetScrollOffset;
   }

   public void setScrollOffset(double offset) {
      this.targetScrollOffset = Math.max(0.0, Math.min(this.maxScroll, offset));
      this.scrollOffset = this.targetScrollOffset;
   }
}
