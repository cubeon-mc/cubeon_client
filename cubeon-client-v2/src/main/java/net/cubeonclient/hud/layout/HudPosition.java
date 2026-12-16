package net.cubeonclient.hud.layout;

public abstract class HudPosition {
   private int hudX = 5;
   private int hudY = 5;
   private float hudScale = 2.0F;
   private boolean defaultPosition = true;
   private boolean defaultScale = true;
   private int edgeX;
   private int edgeY;
   private boolean preview;
   private int previewX;
   private int previewY;
   private float previewScale;
   public static final int ANCHOR_START = -1;
   public static final int ANCHOR_CENTER = 0;
   public static final int ANCHOR_END = 1;
   private int anchorWidth;
   private int anchorHeight;
   private int anchorX = -1;
   private int anchorY = -1;
   private float anchorScale;
   private boolean resolving;

   public final int getHudEdgeX() {
      return this.edgeX;
   }

   public final int getHudEdgeY() {
      return this.edgeY;
   }

   public final void setHudEdges(int horizontal, int vertical) {
      this.edgeX = Integer.signum(horizontal);
      this.edgeY = Integer.signum(vertical);
   }

   protected boolean isHudStackItem() {
      return false;
   }

   protected boolean modernHudLayout() {
      return false;
   }

   protected int hudPadX() {
      return 5;
   }

   protected int hudPadY() {
      return 4;
   }

   public final int getHudPadX() {
      return this.hudUnpadded() ? 0 : this.hudPadX();
   }

   public final int getHudPadY() {
      return this.hudUnpadded() ? 0 : this.hudPadY();
   }

   public final boolean isHudPreview() {
      return this.preview || this.isHudEditing();
   }

   protected boolean isHudEditing() {
      return false;
   }

   protected final boolean isHudPreviewPanel() {
      return this.preview;
   }

   public final void withHudPreview(int x, int y, int width, int height, Runnable render) {
      if (this.preview) {
         throw new IllegalStateException("Nested HUD preview");
      }

      float scale = this.getHudScale();
      this.preview = true;

      try {
         double fit = Math.min((double)Math.max(1, width - 32) / this.getHudVisibleWidth(), (double)Math.max(1, height - 32) / this.getHudVisibleHeight());
         this.previewScale = (float)Math.min(scale, fit);
         this.previewX = x
            + (width - (int)Math.ceil(this.getHudVisibleWidth() * this.previewScale)) / 2
            + (int)Math.ceil(this.getHudOffsetX() * this.previewScale);
         this.previewY = y
            + (height - (int)Math.ceil(this.getHudVisibleHeight() * this.previewScale)) / 2
            + (int)Math.ceil(this.getHudOffsetY() * this.previewScale);
         render.run();
      } finally {
         this.preview = false;
      }
   }

   public final void clampHudPosition(int width, int height) {
      int[] bounds = this.getHudBounds();
      int left = Math.max(0, Math.min(bounds[0], Math.max(0, width - bounds[2])));
      int top = Math.max(0, Math.min(bounds[1], Math.max(0, height - bounds[3])));
      if (left != bounds[0] || top != bounds[1]) {
         this.setHudPosition(this.getHudX() + left - bounds[0], this.getHudY() + top - bounds[1]);
      }
   }

   public final void resizeHud(float scale, int width, int height) {
      int[] before = this.getHudBounds();
      double limit = Math.min((double)width / this.getHudVisibleWidth(), (double)height / this.getHudVisibleHeight());
      float fitted = (float)Math.min(scale, limit);
      int[] box = HudControls.bounds(0, 0, this.getHudVisibleWidth(), this.getHudVisibleHeight(), fitted, this.getHudOffsetX(), this.getHudOffsetY());
      if (box[2] > width || box[3] > height) {
         float low = 0.01F;
         float high = fitted;

         for (int i = 0; i < 32; i++) {
            float middle = (low + high) / 2.0F;
            box = HudControls.bounds(0, 0, this.getHudVisibleWidth(), this.getHudVisibleHeight(), middle, this.getHudOffsetX(), this.getHudOffsetY());
            if (box[2] <= width && box[3] <= height) {
               low = middle;
            } else {
               high = middle;
            }
         }

         fitted = low;
      }

      boolean stacked = this.defaultPosition && this.isHudStackItem();
      this.setHudScale(fitted);
      if (!stacked) {
         int[] after = this.getHudBounds();
         int dx = before[0] == 0 ? -after[0] : (before[0] + before[2] == width ? width - after[0] - after[2] : 0);
         int dy = before[1] == 0 ? -after[1] : (before[1] + before[3] == height ? height - after[1] - after[3] : 0);
         this.setHudPosition(this.getHudX() + dx, this.getHudY() + dy);
         this.clampHudPosition(width, height);
         if (this.modernHudLayout() && this.hasViewport() && !this.defaultPosition && this.anchorWidth == 0) {
            this.anchorHere(this.getHudBounds());
         }
      }
   }

   protected abstract boolean hasViewport();

   protected abstract int viewportWidth();

   protected abstract int viewportHeight();

   protected abstract float vanillaScale();

   public abstract String getName();

   public abstract int getHudWidth();

   public abstract int getHudHeight();

   protected boolean hasHudBackground() {
      return true;
   }

   private boolean hudUnpadded() {
      return "Keystrokes".equals(this.getName())
         || "ScoreboardMod".equals(this.getName())
         || "Block Overlay".equals(this.getName())
         || "Notifications".equals(this.getName())
         || "DamageIndicator".equals(this.getName());
   }

   public int getHudOffsetX() {
      return this.hasHudBackground() ? this.getHudPadX() : 0;
   }

   public int getHudOffsetY() {
      return this.getHudOffsetX() == 0 ? 0 : this.getHudPadY();
   }

   public final int getHudVisibleWidth() {
      return Math.max(1, this.getHudWidth() - (!this.hasHudBackground() ? this.getHudPadX() * 2 : 0));
   }

   public final int getHudVisibleHeight() {
      int height = this.getHudHeight();
      return Math.max(1, !this.hasHudBackground() && this.getHudPadX() != 0 ? this.hudContentHeight(height) : height);
   }

   protected int hudContentHeight(int paddedHeight) {
      return paddedHeight - this.getHudPadY() * 2;
   }

   public final int[] getHudBounds() {
      return HudControls.bounds(
         this.getHudX(), this.getHudY(), this.getHudVisibleWidth(), this.getHudVisibleHeight(), this.getHudScale(), this.getHudOffsetX(), this.getHudOffsetY()
      );
   }

   public final boolean usesDefaultHudPosition() {
      return this.defaultPosition;
   }

   public final void resetHudPosition() {
      this.defaultPosition = true;
      this.edgeX = this.edgeY = 0;
      this.anchorWidth = this.anchorHeight = 0;
   }

   public final void resetHudPlacement() {
      this.resetHudPosition();
      if (!this.defaultScale && this.hasViewport() && DefaultHudLayout.hasPosition(this.getName())) {
         float own = this.hudScale;
         this.defaultScale = true;
         float normal = this.getHudScale();
         if (Math.abs(own - normal) > 0.02F * Math.max(0.01F, normal)) {
            this.defaultScale = false;
         }
      }
   }

   public final int getHudAnchorWidth() {
      return this.anchorWidth;
   }

   public final int getHudAnchorHeight() {
      return this.anchorHeight;
   }

   public final void setHudAnchorViewport(int width, int height) {
      this.anchorWidth = Math.max(0, width);
      this.anchorHeight = Math.max(0, height);
      this.anchorX = this.anchorWidth > 0 && this.hudX > this.anchorWidth / 2 ? 1 : -1;
      this.anchorY = this.anchorHeight > 0 && this.hudY > this.anchorHeight / 2 ? 1 : -1;
      this.anchorScale = 0.0F;
   }

   public final int getStoredHudX() {
      return this.hudX;
   }

   public final int getStoredHudY() {
      return this.hudY;
   }

   public final int getHudAnchorX() {
      return this.anchorX;
   }

   public final int getHudAnchorY() {
      return this.anchorY;
   }

   public final float getHudAnchorScale() {
      return this.anchorScale;
   }

   public final void setHudAnchorSides(int horizontal, int vertical, float scale) {
      this.anchorX = Integer.signum(horizontal);
      this.anchorY = Integer.signum(vertical);
      this.anchorScale = scale > 0.0F && scale <= 10.0F ? scale : 0.0F;
   }

   private static int anchorSide(int start, int size, int extent) {
      int middle = extent / 2;
      int own = start + size / 2;
      if ((start > middle || start + size < middle) && (own * 3 < extent || own * 3 > extent * 2)) {
         return own > middle ? 1 : -1;
      } else {
         return 0;
      }
   }

   public final float getNormalHudScale() {
      if (this.hasViewport() && DefaultHudLayout.hasPosition(this.getName())) {
         boolean ownScale = !this.defaultScale;
         boolean inPreview = this.preview;
         this.defaultScale = true;
         this.preview = false;

         try {
            return this.getHudScale();
         } finally {
            this.defaultScale = !ownScale;
            this.preview = inPreview;
         }
      } else {
         return 0.0F;
      }
   }

   public final HudPosition.Saved saveHudState() {
      return new HudPosition.Saved(this);
   }

   public final void restoreHudState(HudPosition.Saved saved) {
      this.hudX = saved.x;
      this.hudY = saved.y;
      this.edgeX = saved.edgeX;
      this.edgeY = saved.edgeY;
      this.anchorWidth = saved.anchorWidth;
      this.anchorHeight = saved.anchorHeight;
      this.hudScale = saved.scale;
      this.defaultPosition = saved.defaultPosition;
      this.defaultScale = saved.defaultScale;
      this.anchorX = saved.anchorX;
      this.anchorY = saved.anchorY;
      this.anchorScale = saved.anchorScale;
   }

   public final float getStoredHudScale() {
      return this.hudScale;
   }

   public final boolean usesDefaultHudScale() {
      return this.defaultScale;
   }

   public final void resetHudScale() {
      this.defaultScale = true;
   }

   protected final int hudListRows() {
      if (!this.hasViewport()) {
         return Integer.MAX_VALUE;
      }

      float scale = DefaultHudLayout.scale(this.viewportWidth(), this.viewportHeight());
      int gap = Math.max(4, Math.round(6.0F * DefaultHudLayout.scale(this.viewportWidth(), this.viewportHeight())));
      int top = gap * 5 + Math.round(34.0F * scale);
      return Math.max(1, (int)((this.viewportHeight() * 0.38F - top - gap) / (17.0F * scale)));
   }

   public int getHudX() {
      if (this.preview) {
         return this.previewX;
      } else if (!this.defaultPosition && this.edgeX != 0 && this.hasViewport()) {
         return this.edgeX < 0
            ? HudControls.ceilPixel((double)this.getHudOffsetX() * this.getHudScale())
            : this.viewportWidth() - HudControls.ceilPixel((double)(this.getHudVisibleWidth() - this.getHudOffsetX()) * this.getHudScale());
      } else if (this.defaultPosition) {
         return DefaultHudLayout.hasPosition(this.getName()) && this.hasViewport() ? this.defaultPoint()[0] : this.hudX;
      } else {
         return this.modernHudLayout() && this.hasViewport() ? this.onScreen(true) : this.hudX;
      }
   }

   private int onScreen(boolean horizontal) {
      int extent = horizontal ? this.viewportWidth() : this.viewportHeight();
      int placedOn = horizontal ? this.anchorWidth : this.anchorHeight;
      int side = horizontal ? this.anchorX : this.anchorY;
      int value = horizontal ? this.hudX : this.hudY;
      if (placedOn > 0 && side != -1) {
         value += side == 1 ? extent - placedOn : extent / 2 - placedOn / 2;
      }

      if (this.resolving) {
         return value;
      }

      this.resolving = true;

      try {
         double scale = this.getHudScale();
         int offset = horizontal ? this.getHudOffsetX() : this.getHudOffsetY();
         int size = horizontal ? this.getHudVisibleWidth() : this.getHudVisibleHeight();
         if (placedOn > 0 && this.anchorScale > 0.0F && scale != this.anchorScale) {
            double held = side == -1 ? offset : (side == 1 ? offset - size : offset - size / 2.0);
            value += (int)Math.round(held * (scale - this.anchorScale));
         }

         int low = HudControls.floorPixel(value - offset * scale);
         int high = HudControls.ceilPixel(value + (size - offset) * scale);
         int kept = Math.max(0, Math.min(low, Math.max(0, extent - (high - low))));
         return value + kept - low;
      } finally {
         this.resolving = false;
      }
   }

   public int getHudY() {
      if (this.preview) {
         return this.previewY;
      } else if (!this.defaultPosition && this.edgeY != 0 && this.hasViewport()) {
         return this.edgeY < 0
            ? HudControls.ceilPixel((double)this.getHudOffsetY() * this.getHudScale())
            : this.viewportHeight() - HudControls.ceilPixel((double)(this.getHudVisibleHeight() - this.getHudOffsetY()) * this.getHudScale());
      } else if (this.defaultPosition) {
         return DefaultHudLayout.hasPosition(this.getName()) && this.hasViewport() ? this.defaultPoint()[1] : this.hudY;
      } else {
         return this.modernHudLayout() && this.hasViewport() ? this.onScreen(false) : this.hudY;
      }
   }

   public float getHudScale() {
      if (this.preview) {
         return this.previewScale;
      }

      if (this.defaultScale && DefaultHudLayout.hasPosition(this.getName()) && this.hasViewport()) {
         float scale = this.isHudStackItem()
            ? ReadableHudLayout.referenceScale(this.getName()) * ReadableHudLayout.viewportScale(this.viewportWidth(), this.viewportHeight())
            : ReadableHudLayout.scale(this.getName(), this.viewportWidth(), this.viewportHeight(), this.getHudWidth(), this.getHudHeight(), this.vanillaScale());
         if (!this.defaultPosition
            && !this.modernHudLayout()
            && this.hudX >= 0
            && this.hudY >= 0
            && this.hudX < this.viewportWidth()
            && this.hudY < this.viewportHeight()) {
            double limit = scale;
            if (this.edgeX == 0 && this.getHudOffsetX() > 0) {
               limit = Math.min(limit, (double)this.hudX / this.getHudOffsetX());
            }

            if (this.edgeY == 0 && this.getHudOffsetY() > 0) {
               limit = Math.min(limit, (double)this.hudY / this.getHudOffsetY());
            }

            limit = Math.min(
               limit,
               this.edgeX == 0
                  ? (double)(this.viewportWidth() - this.hudX) / Math.max(1, this.getHudVisibleWidth() - this.getHudOffsetX())
                  : (double)this.viewportWidth() / this.getHudVisibleWidth()
            );
            limit = Math.min(
               limit,
               this.edgeY == 0
                  ? (double)(this.viewportHeight() - this.hudY) / Math.max(1, this.getHudVisibleHeight() - this.getHudOffsetY())
                  : (double)this.viewportHeight() / this.getHudVisibleHeight()
            );
            scale = (float)limit;
            if (scale > limit) {
               scale = Math.nextDown(scale);
            }
         }

         return Math.max(0.01F, scale);
      } else {
         return !this.modernHudLayout() && this.defaultPosition && DefaultHudLayout.hasPosition(this.getName()) && this.hasViewport()
            ? this.hudScale * DefaultHudLayout.scale(this.viewportWidth(), this.viewportHeight()) / 2.0F
            : this.hudScale;
      }
   }

   protected int[] defaultPoint() {
      boolean readable = this.defaultScale || this.modernHudLayout();
      int width = readable ? (int)Math.ceil(this.getHudVisibleWidth() * this.getHudScale()) : Math.round(this.getHudVisibleWidth() * this.getHudScale());
      int height = readable ? (int)Math.ceil(this.getHudVisibleHeight() * this.getHudScale()) : Math.round(this.getHudVisibleHeight() * this.getHudScale());
      int[] point = readable
         ? ReadableHudLayout.position(this.getName(), this.viewportWidth(), this.viewportHeight(), width, height, this.vanillaScale())
         : DefaultHudLayout.position(this.getName(), this.viewportWidth(), this.viewportHeight(), width, height, this.vanillaScale());
      point[0] += (int)Math.ceil(this.getHudOffsetX() * this.getHudScale());
      point[1] += (int)Math.ceil(this.getHudOffsetY() * this.getHudScale());
      return point;
   }

   public void setHudX(int x) {
      this.setHudPosition(x, this.getHudY());
   }

   public void setHudY(int y) {
      this.setHudPosition(this.getHudX(), y);
   }

   public void setHudPosition(int x, int y) {
      if (this.defaultPosition || this.defaultScale) {
         this.hudScale = this.getHudScale();
      }

      this.hudX = x;
      this.hudY = y;
      this.defaultPosition = false;
      if (!this.modernHudLayout()) {
         this.defaultScale = false;
      }

      this.edgeX = this.edgeY = 0;
      this.anchorWidth = this.anchorHeight = 0;
      this.anchorScale = 0.0F;
      if (this.hasViewport()) {
         int[] bounds = HudControls.bounds(
            x, y, this.getHudVisibleWidth(), this.getHudVisibleHeight(), this.hudScale, this.getHudOffsetX(), this.getHudOffsetY()
         );
         this.edgeX = bounds[0] == 0 ? -1 : (bounds[0] + bounds[2] == this.viewportWidth() ? 1 : 0);
         this.edgeY = bounds[1] == 0 ? -1 : (bounds[1] + bounds[3] == this.viewportHeight() ? 1 : 0);
         if (this.modernHudLayout() && this.isHudEditing()) {
            this.anchorHere(bounds);
         }
      }
   }

   private void anchorHere(int[] bounds) {
      this.anchorWidth = this.viewportWidth();
      this.anchorHeight = this.viewportHeight();
      this.anchorX = anchorSide(bounds[0], bounds[2], this.anchorWidth);
      this.anchorY = anchorSide(bounds[1], bounds[3], this.anchorHeight);
      this.anchorScale = this.hudScale;
   }

   public void setHudScale(float scale) {
      if (this.defaultPosition && this.hasViewport() && !this.isHudStackItem()) {
         int[] point = this.defaultPoint();
         this.setHudPosition(point[0], point[1]);
      }

      this.setStoredHudScale(scale);
   }

   public final void setStoredHudScale(float scale) {
      this.hudScale = Math.max(0.01F, Math.min(10.0F, scale));
      this.defaultScale = false;
   }

   public static final class Saved {
      private final int x;
      private final int y;
      private final int edgeX;
      private final int edgeY;
      private final int anchorWidth;
      private final int anchorHeight;
      private final int anchorX;
      private final int anchorY;
      private final float scale;
      private final float anchorScale;
      private final boolean defaultPosition;
      private final boolean defaultScale;

      private Saved(HudPosition from) {
         this.x = from.hudX;
         this.y = from.hudY;
         this.edgeX = from.edgeX;
         this.edgeY = from.edgeY;
         this.anchorWidth = from.anchorWidth;
         this.anchorHeight = from.anchorHeight;
         this.scale = from.hudScale;
         this.defaultPosition = from.defaultPosition;
         this.defaultScale = from.defaultScale;
         this.anchorX = from.anchorX;
         this.anchorY = from.anchorY;
         this.anchorScale = from.anchorScale;
      }

      public boolean same(HudPosition.Saved other) {
         if (other != null && this.defaultPosition == other.defaultPosition && this.defaultScale == other.defaultScale) {
            return this.defaultPosition || this.x == other.x && this.y == other.y && this.edgeX == other.edgeX && this.edgeY == other.edgeY
               ? this.defaultScale || this.scale == other.scale
               : false;
         } else {
            return false;
         }
      }
   }
}
