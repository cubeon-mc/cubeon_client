package net.cubeonclient.hud.gui.components;

import java.util.function.BooleanSupplier;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.input.ValueEditor;
import net.cubeonclient.hud.layout.SettingsText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

public abstract class UIComponent {
   protected ValueEditor valueEditor;
   protected static final int CONTENT_INSET = 12;
   protected int x;
   protected int y;
   protected int width;
   protected int height;
   protected boolean visible = true;
   protected boolean hovered = false;
   protected int popupTop;
   protected int popupBottom = Integer.MAX_VALUE;
   protected BooleanSupplier visibilityCheck = () -> true;

   public UIComponent(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public abstract void render(GuiGraphicsExtractor var1, int var2, int var3, float var4);

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      return this.isHovered(event.x(), event.y());
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      return false;
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      return false;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizAmount, double vertAmount) {
      return false;
   }

   public boolean keyPressed(KeyEvent event) {
      return this.valueEditor != null
         && this.valueEditor
            .key(
               event.key(),
               (event.modifiers() & 10) != 0,
               () -> Minecraft.getInstance().keyboardHandler.getClipboard(),
               value -> Minecraft.getInstance().keyboardHandler.setClipboard(value)
            );
   }

   public boolean charTyped(CharacterEvent event) {
      return this.valueEditor != null && this.valueEditor.character(event.codepoint());
   }

   public void setPopupBounds(int top, int bottom) {
      this.popupTop = top;
      this.popupBottom = bottom;
   }

   protected int popupY(int popupHeight) {
      return Math.max(this.popupTop + 4, Math.min(this.y + this.height + 4, this.popupBottom - popupHeight - 4));
   }

   public void closeOverlay() {
      if (this.valueEditor != null) {
         this.valueEditor.commit();
      }
   }

   protected String fitText(Minecraft mc, String text, int maxWidth) {
      return SettingsText.fit(text, maxWidth, value -> this.uiTextWidth(mc, value));
   }

   protected boolean isHovered(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height;
   }

   protected void drawUiText(GuiGraphicsExtractor graphics, Minecraft mc, String text, int textX, int textY, int color) {
      float scale = CubeOnFonts.bodyScale();
      graphics.pose().pushMatrix();
      graphics.pose().translate(textX, textY);
      graphics.pose().scale(scale, scale);
      graphics.pose().translate(-textX, -textY);
      graphics.text(mc.font, CubeOnFonts.body(text), textX, textY, color, false);
      graphics.pose().popMatrix();
   }

   protected int uiTextWidth(Minecraft mc, String text) {
      return Math.round(mc.font.width(CubeOnFonts.body(text)) * CubeOnFonts.bodyScale());
   }

   protected int centeredTextY(Minecraft mc, int boxY, int boxHeight) {
      int lineHeight = Math.round(9.0F * CubeOnFonts.bodyScale());
      return boxY + (boxHeight - lineHeight) / 2 + 1;
   }

   public int getX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public boolean isVisible() {
      return this.visible && this.visibilityCheck.getAsBoolean();
   }

   public void setX(int x) {
      this.x = x;
   }

   public void setY(int y) {
      this.y = y;
   }

   public void setPosition(int x, int y) {
      this.x = x;
      this.y = y;
   }

   public void setVisible(boolean visible) {
      this.visible = visible;
   }

   public void setVisibilityCheck(BooleanSupplier check) {
      this.visibilityCheck = check;
   }
}
