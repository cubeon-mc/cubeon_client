package net.cubeonclient.hud.layout;

import net.cubeonclient.hud.gui.Fx;
public final class HudEditorHelp {
   private static final String[][] ROWS = new String[][]{
      {"Mouse 1 + drag", "Select and move"},
      {"Mouse 2 + drag", "Select multiple modules"},
      {"Scroll", "Resize hovered module"},
      {"Ctrl + arrows", "Move in larger steps"},
      {"Shift + arrows", "Move precisely"},
      {"Tab", "Select next module"},
      {"Space", "Reset selected sizes"},
      {"Arrow keys", "Move selected modules"}
   };
   private String[][] rows = ROWS;
   private boolean open;
   private boolean pressed;
   private int x;
   private int y;
   private int size;
   private int panelY;
   private int panelWidth;
   private int panelHeight;
   private float scale;
   private float maxScale = 1.5F;

   public void setMaxScale(float maxScale) {
      this.maxScale = Math.max(0.1F, maxScale);
   }

   public String[][] rows() {
      return this.rows;
   }

   public int[] geometry() {
      return new int[]{this.x, this.y, this.size, this.panelY, this.panelWidth, this.panelHeight};
   }

   public float scale() {
      return this.scale;
   }

   public void setRows(String[][] rows) {
      if (rows != null && rows.length > 0) {
         this.rows = rows;
      }
   }

   public boolean isOpen() {
      return this.open;
   }

   private int designHeight() {
      return 62 + this.rows.length * 33;
   }

   public void layout(int width, int height) {
      this.scale = Math.max(0.1F, Math.min(this.maxScale, Math.min((width - 24) / 390.0F, (float)(height - 80) / this.designHeight())));
      this.x = Math.min(16, Math.max(0, width / 20));
      this.size = MenuIconButton.SIZE;
      this.y = Math.max(0, height - this.x - this.size);
      this.panelWidth = Math.round(390.0F * this.scale);
      this.panelHeight = Math.round(this.designHeight() * this.scale);
      this.panelY = Math.max(0, this.y - Math.round(10.0F * this.scale) - this.panelHeight);
   }

   public boolean contains(double mouseX, double mouseY) {
      return inside(mouseX, mouseY, this.x, this.y, this.size, this.size)
         || this.open && inside(mouseX, mouseY, this.x, this.panelY, this.panelWidth, this.panelHeight);
   }

   public boolean click(double mouseX, double mouseY, int button) {
      if (!this.contains(mouseX, mouseY)) {
         return false;
      }

      if (button == 0 && inside(mouseX, mouseY, this.x, this.y, this.size, this.size)) {
         this.pressed = true;
         this.open = !this.open;
      }

      return true;
   }

   public void release(int button) {
      if (button == 0) {
         this.pressed = false;
      }
   }

   public void render(HudEditorHelp.Canvas canvas, double mouseX, double mouseY) {
      this.renderButton(canvas, mouseX, mouseY);
      if (this.open) {
         this.renderPanel(canvas);
      }
   }

   public void renderButton(HudEditorHelp.Canvas canvas, double mouseX, double mouseY) {
      boolean hovered = inside(mouseX, mouseY, this.x, this.y, this.size, this.size);
      canvas.button(this.x, this.y, this.size, hovered, this.pressed && hovered);
   }

   public void renderPanel(HudEditorHelp.Canvas canvas) {
      HudPanel.draw(
         (bx, by, w, h, color) -> canvas.box(bx, by, w, h, 0, color),
         this.x,
         this.panelY,
         this.panelWidth,
         this.panelHeight,
         Fx.alpha(Fx.PANEL, 245),
         Fx.alpha(Fx.PANEL, 245),
         Math.max(2, Math.round(3.0F * this.scale))
      );
      canvas.text("SHORTCUTS & MOVEMENT", this.px(14), this.py(14), 1.3F * this.scale, 0xFF46BA34);
      canvas.box(this.px(169), this.py(43), 1, Math.round((this.rows.length * 33 + 4) * this.scale), 0, Fx.BAR_BORDER);

      for (int i = 0; i < this.rows.length; i++) {
         int rowY = 46 + i * 33;
         HudPanel.draw(
            (x, y, w, h, color) -> canvas.box(x, y, w, h, 0, color),
            this.px(14),
            this.py(rowY),
            Math.round(142.0F * this.scale),
            Math.round(24.0F * this.scale),
            -1726605802,
            1440210144,
            Math.max(2, Math.round(3.0F * this.scale))
         );
         canvas.text(this.rows[i][0], this.px(22), this.py(rowY + 8), this.scale, -855310);
         canvas.text(this.rows[i][1], this.px(182), this.py(rowY + 8), this.scale, -3092272);
      }
   }

   private int px(int offset) {
      return this.x + Math.round(offset * this.scale);
   }

   private int py(int offset) {
      return this.panelY + Math.round(offset * this.scale);
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   public interface Canvas {
      void button(int var1, int var2, int var3, boolean var4, boolean var5);

      void box(int var1, int var2, int var3, int var4, int var5, int var6);

      void text(String var1, int var2, int var3, float var4, int var5);
   }
}
