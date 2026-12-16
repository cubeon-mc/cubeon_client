package net.cubeonclient.hud.layout;

public final class PresetListLayout {
   private final int x;
   private final int y;
   private final int width;
   private final int height;

   public PresetListLayout(int panelX, int panelY, int panelWidth, int panelHeight, int contentTop) {
      this.x = panelX + 24;
      this.y = panelY + contentTop;
      this.width = Math.max(1, panelWidth - 48);
      this.height = Math.max(1, panelHeight - contentTop - 24);
   }

   public int x() {
      return this.x;
   }

   public int y() {
      return this.y;
   }

   public int width() {
      return this.width;
   }

   public int height() {
      return this.height;
   }

   public int rowX() {
      return this.x + 10;
   }

   public int rowWidth() {
      return Math.max(1, this.width - 20 - 12);
   }

   public int maximum(int count, int rowHeight, int gap) {
      return Math.max(0, count * rowHeight + Math.max(0, count - 1) * gap - this.height);
   }

   public boolean contains(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
   }

   public boolean applyHit(double mouseX, double mouseY, int rowY, int rowHeight, int applyWidth) {
      int applyX = this.rowX() + this.rowWidth() - applyWidth - 14;
      int applyY = rowY + (rowHeight - 32) / 2;
      return applyY >= this.y
         && applyY + 32 <= this.y + this.height
         && this.contains(mouseX, mouseY)
         && mouseX >= applyX
         && mouseX < applyX + applyWidth
         && mouseY >= applyY
         && mouseY < applyY + 32;
   }
}
