package net.cubeonclient.hud.gui.widgets;

import java.util.function.Consumer;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.render.AnimationUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class CategoryButton {
   private final Category category;
   private int x;
   private int y;
   private final int width;
   private final int height;
   private boolean selected;
   private final Consumer<Category> onClick;
   private float hoverProgress;
   private float selectProgress;
   private long lastUpdate = System.currentTimeMillis();

   public CategoryButton(Category category, int x, int y, int width, int height, Consumer<Category> onClick) {
      this.category = category;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.onClick = onClick;
   }

   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      Minecraft mc = Minecraft.getInstance();
      boolean hovered = mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height;
      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.hoverProgress = AnimationUtils.smoothDelta(this.hoverProgress, hovered ? 1.0F : 0.0F, 0.3F, delta * 60.0F);
      this.selectProgress = AnimationUtils.smoothDelta(this.selectProgress, this.selected ? 1.0F : 0.0F, 0.25F, delta * 60.0F);
      CubeOnUI.button(graphics, this.x, this.y, this.width, this.height, this.selected, hovered);
      String icon = this.category.getIcon();
      int iconX = this.x + 8;
      int iconY = this.y + (this.height - 8) / 2;
      int iconColor = this.selected ? -1 : -6052957;
      graphics.text(mc.font, icon, iconX, iconY, iconColor, false);
      String name = this.category.getDisplayName();
      int textX = this.x + 24;
      int textY = this.y + (this.height - 8) / 2;
      int textColor = this.selected ? -1 : CubeOnUI.blend(-6052957, -1, this.hoverProgress);
      graphics.text(mc.font, name, textX, textY, textColor, this.selected);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      double mouseX = event.x();
      double mouseY = event.y();
      if (event.button() == 1 && mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height) {
         if (this.onClick != null) {
            this.onClick.accept(this.category);
         }

         return true;
      } else {
         return false;
      }
   }

   public Category getCategory() {
      return this.category;
   }

   public boolean isSelected() {
      return this.selected;
   }

   public void setSelected(boolean selected) {
      this.selected = selected;
   }

   public int getY() {
      return this.y;
   }

   public void setY(int y) {
      this.y = y;
   }
}
