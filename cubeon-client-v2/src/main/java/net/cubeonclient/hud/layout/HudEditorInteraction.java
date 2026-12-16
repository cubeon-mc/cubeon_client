package net.cubeonclient.hud.layout;

import java.util.List;
import java.util.function.Supplier;

public final class HudEditorInteraction {
   public final HudSelection selection = new HudSelection();
   public final HudEditorHelp help = new HudEditorHelp();
   private final Supplier<? extends List<? extends HudPosition>> modules;
   private final Runnable save;
   private HudPosition dragging;
   private HudPosition context;
   private HudResize resize;
   private int offsetX;
   private int offsetY;
   private int width;
   private int height;
   private int chromeButton = -1;
   public boolean ownControls;

   public HudEditorInteraction(Supplier<? extends List<? extends HudPosition>> modules, Runnable save) {
      this.modules = modules;
      this.save = save;
   }

   public void layout(int width, int height) {
      this.selection.retain((List<? extends HudPosition>)this.modules.get());
      this.width = width;
      this.height = height;
      this.help.layout(width, height);
   }

   public void clear() {
      this.help.release(0);
      this.selection.clear();
      this.dragging = this.context = null;
      this.resize = null;
      this.chromeButton = -1;
   }

   public boolean click(double x, double y, int button) {
      if (this.help.click(x, y, button)) {
         this.chromeButton = button;
         return true;
      }

      if (button == 1) {
         this.selection.begin(x, y);
         this.context = this.hit(x, y);
         return true;
      }

      if (button != 0) {
         return false;
      }

      for (HudPosition module : this.modules.get()) {
         if (this.selection.contains(module)) {
            int corner = HudControls.cornerAt(module.getHudBounds(), x, y);
            if (corner >= 0) {
               if (this.selection.size() == 1) {
                  return false;
               }

               this.resize = new HudResize(module, corner, x, y);
               return true;
            }
         }
      }

      HudPosition first = this.selection.first();
      if (first != null && !this.ownControls) {
         int[] bounds = first.getHudBounds();
         if (HudControls.contains(HudControls.settings(bounds, this.width, this.height), x, y)
            || HudControls.contains(HudControls.delete(bounds, this.width, this.height), x, y)) {
            return false;
         }
      }

      HudPosition hovered = this.hit(x, y);
      if (hovered == null) {
         this.selection.clear();
         return false;
      }

      if (!this.selection.contains(hovered)) {
         this.selection.select(hovered);
      }

      if (this.selection.size() == 1) {
         return false;
      }

      this.dragging = hovered;
      this.offsetX = (int)x - hovered.getHudX();
      this.offsetY = (int)y - hovered.getHudY();
      return true;
   }

   public boolean drag(double x, double y) {
      if (this.chromeButton >= 0) {
         return true;
      }

      if (this.selection.isSelecting()) {
         this.selection.update(x, y, (List<? extends HudPosition>)this.modules.get());
         return true;
      }

      if (this.resize != null) {
         this.resize.drag(x, y, this.width, this.height);
         return true;
      }

      if (this.dragging == null) {
         return false;
      }

      this.selection.move((int)x - this.offsetX - this.dragging.getHudX(), (int)y - this.offsetY - this.dragging.getHudY(), this.width, this.height);
      return true;
   }

   public boolean release(int button) {
      this.help.release(button);
      if (this.chromeButton == button) {
         this.chromeButton = -1;
         return true;
      }

      if (button == 1 && this.selection.isSelecting()) {
         if (this.selection.wasDragged()) {
            this.context = null;
         } else if (this.context != null) {
            this.selection.select(this.context);
         }

         this.selection.end();
         return true;
      } else {
         if (button != 0 || this.dragging == null && this.resize == null) {
            return false;
         }

         this.dragging = null;
         this.resize = null;
         this.save.run();
         return true;
      }
   }

   public HudPosition takeContextTarget() {
      HudPosition target = this.context;
      this.context = null;
      return target;
   }

   public boolean scroll(double x, double y, double amount) {
      if (this.help.contains(x, y)) {
         return true;
      }

      HudPosition hovered = this.hit(x, y);
      if (hovered == null) {
         return false;
      }

      if (amount != 0.0) {
         hovered.resizeHud(Math.max(0.1F, Math.min(10.0F, hovered.getHudScale() * (float)Math.pow(1.1, amount))), this.width, this.height);
         this.save.run();
      }

      return true;
   }

   public boolean key(HudEditorInteraction.Key key, boolean control, boolean shift) {
      if (key == HudEditorInteraction.Key.OTHER) {
         return false;
      }

      if (key == HudEditorInteraction.Key.TAB) {
         this.selection.next((List<? extends HudPosition>)this.modules.get());
         return true;
      }

      if (key == HudEditorInteraction.Key.SPACE) {
         this.selection.resetSize();
      } else {
         int step = control ? 10 : (shift ? 1 : 3);
         this.selection
            .move(
               key == HudEditorInteraction.Key.LEFT ? -step : (key == HudEditorInteraction.Key.RIGHT ? step : 0),
               key == HudEditorInteraction.Key.UP ? -step : (key == HudEditorInteraction.Key.DOWN ? step : 0),
               this.width,
               this.height
            );
      }

      this.save.run();
      return true;
   }

   private HudPosition hit(double x, double y) {
      HudPosition primary = this.selection.first();
      if (primary != null && HudControls.contains(primary.getHudBounds(), x, y)) {
         return primary;
      }

      for (HudPosition module : this.modules.get()) {
         if (this.selection.contains(module) && HudControls.contains(module.getHudBounds(), x, y)) {
            return module;
         }
      }

      List<? extends HudPosition> values = (List<? extends HudPosition>)this.modules.get();

      for (int i = values.size() - 1; i >= 0; i--) {
         HudPosition module = values.get(i);
         if (HudControls.contains(module.getHudBounds(), x, y)) {
            return module;
         }
      }

      return null;
   }

   public enum Key {
      LEFT,
      RIGHT,
      UP,
      DOWN,
      TAB,
      SPACE,
      OTHER;
   }
}
