package net.cubeonclient.hud.layout;

public final class ModPreviewLayout {
   public static final int CONTENT_TOP = 88;
   public boolean visible = true;
   public int x;
   public int y;
   public int width;
   public int height;
   public int settingsWidth;
   public int contentTop;
   public int[] previewButton;
   public int[] resetButton;
   public int[] preview;

   public int viewportX() {
      return this.x + 24;
   }

   public int viewportWidth() {
      return Math.max(1, this.settingsWidth - 48);
   }

   public int viewportHeight() {
      return Math.max(1, this.height - this.contentTop - 24);
   }

   public int rowX() {
      return this.viewportX();
   }

   public int rowWidth() {
      return Math.max(1, this.viewportWidth() - 32);
   }

   public void moduleResetButton(int textWidth) {
      int right = this.resetButton[0] + this.resetButton[2];
      this.resetButton[2] = Math.min(this.resetButton[2], Math.max(1, textWidth + 24));
      this.resetButton[0] = right - this.resetButton[2];
      this.previewButton[0] = this.resetButton[0] - 12 - this.previewButton[2];
   }

   public void clientSettingsHeader() {
      this.contentTop = 88;
      this.resetButton[1] = this.y + (76 - this.resetButton[3]) / 2;
   }

   public void layout(int viewportWidth, int viewportHeight, boolean supported) {
      this.layout(viewportWidth, viewportHeight, supported, 0);
   }

   public static int[] menuBounds(int viewportWidth, int viewportHeight, int minimumWidth) {
      int width = Math.min(Math.max(1, viewportWidth - 24), Math.max((int)(viewportWidth * 0.6F), minimumWidth));
      int height = Math.max(1, (int)(viewportHeight * 0.7F));
      int y = Math.min(Math.max(88, (viewportHeight - height) / 2 + 54), Math.max(0, viewportHeight - height - 12));
      return new int[]{(viewportWidth - width) / 2, y, width, height};
   }

   public void layout(int viewportWidth, int viewportHeight, boolean supported, int minimumWidth) {
      int[] frame = menuBounds(viewportWidth, viewportHeight, minimumWidth);
      this.x = frame[0];
      this.y = frame[1];
      this.width = frame[2];
      this.height = frame[3];
      this.contentTop = this.width < 720 ? 120 : 88;
      this.settingsWidth = this.visible && supported ? this.width * 60 / 100 : this.width;
      int buttonWidth = Math.min(148, Math.max(1, (this.width - 60) / 2));
      int buttonY = this.y + (this.width < 720 ? 72 : 24);
      this.resetButton = new int[]{this.x + this.width - 24 - buttonWidth, buttonY, buttonWidth, 30};
      this.previewButton = new int[]{this.resetButton[0] - buttonWidth - 12, buttonY, buttonWidth, 30};
      int previewWidth = Math.max(1, this.width - this.settingsWidth - 40);
      this.preview = new int[]{
         this.x + this.settingsWidth + 16,
         this.y + this.contentTop + 28,
         previewWidth,
         Math.max(1, Math.min(previewWidth * 3 / 4, this.height - this.contentTop - 64))
      };
   }
}
