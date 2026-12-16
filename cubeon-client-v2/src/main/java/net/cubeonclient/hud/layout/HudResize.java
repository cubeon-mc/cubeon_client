package net.cubeonclient.hud.layout;

public final class HudResize {
   private final HudPosition module;
   private final double startX;
   private final double startY;
   private final double anchorX;
   private final double anchorY;
   private final int signX;
   private final int signY;
   private final int pullX;
   private final int pullY;
   private final int width;
   private final int height;
   private final float startScale;
   private boolean moved;

   public HudResize(HudPosition module, int corner, double mouseX, double mouseY) {
      this.module = module;
      this.startX = mouseX;
      this.startY = mouseY;
      boolean pinned = module.usesDefaultHudPosition() && module.isHudStackItem();
      boolean right = (corner & 1) != 0;
      boolean bottom = (corner & 2) != 0;
      this.signX = !pinned && !right ? -1 : 1;
      this.signY = !pinned && !bottom ? -1 : 1;
      this.pullX = !pinned ? this.signX : (right ? 1 : (bottom ? 0 : -1));
      this.pullY = !pinned ? this.signY : (bottom ? 1 : (right ? 0 : -1));
      this.width = module.getHudVisibleWidth();
      this.height = module.getHudVisibleHeight();
      this.startScale = module.getHudScale();
      int[] bounds = module.getHudBounds();
      this.anchorX = bounds[0] + (this.signX < 0 ? bounds[2] : 0);
      this.anchorY = bounds[1] + (this.signY < 0 ? bounds[3] : 0);
   }

   public void drag(double mouseX, double mouseY, int screenWidth, int screenHeight) {
      if (this.moved || mouseX != this.startX || mouseY != this.startY) {
         this.moved = true;
         double delta = ((mouseX - this.startX) * this.pullX * this.width + (mouseY - this.startY) * this.pullY * this.height)
            / ((double)this.width * this.width * Math.abs(this.pullX) + (double)this.height * this.height * Math.abs(this.pullY));
         int currentWidth = this.module.getHudVisibleWidth();
         int currentHeight = this.module.getHudVisibleHeight();
         double availableX = this.signX < 0 ? this.anchorX : screenWidth - this.anchorX;
         double availableY = this.signY < 0 ? this.anchorY : screenHeight - this.anchorY;
         double limit = Math.min(10.0, Math.min(availableX / currentWidth, availableY / currentHeight));
         float scale = (float)Math.min(limit, Math.max(Math.min(0.5, limit), this.startScale + delta));
         if (scale > limit) {
            scale = Math.nextDown(scale);
         }

         if (!this.fits(scale, currentWidth, currentHeight, screenWidth, screenHeight)) {
            float low = 0.01F;
            float high = scale;

            for (int i = 0; i < 32; i++) {
               float middle = (low + high) / 2.0F;
               if (this.fits(middle, currentWidth, currentHeight, screenWidth, screenHeight)) {
                  low = middle;
               } else {
                  high = middle;
               }
            }

            scale = low;
         }

         this.module.setHudScale(scale);
         if (!this.module.usesDefaultHudPosition() || !this.module.isHudStackItem()) {
            scale = this.module.getHudScale();
            this.module
               .setHudPosition(
                  origin(this.anchorX, this.signX, currentWidth, this.module.getHudOffsetX(), scale),
                  origin(this.anchorY, this.signY, currentHeight, this.module.getHudOffsetY(), scale)
               );
         }
      }
   }

   private boolean fits(float scale, int width, int height, int screenWidth, int screenHeight) {
      int x = origin(this.anchorX, this.signX, width, this.module.getHudOffsetX(), scale);
      int y = origin(this.anchorY, this.signY, height, this.module.getHudOffsetY(), scale);
      int[] bounds = HudControls.bounds(x, y, width, height, scale, this.module.getHudOffsetX(), this.module.getHudOffsetY());
      return bounds[0] >= 0 && bounds[1] >= 0 && bounds[0] + bounds[2] <= screenWidth && bounds[1] + bounds[3] <= screenHeight;
   }

   private static int origin(double anchor, int sign, int size, int offset, float scale) {
      return (int)anchor + (sign < 0 ? -HudControls.ceilPixel((double)(size - offset) * scale) : HudControls.ceilPixel((double)offset * scale));
   }
}
