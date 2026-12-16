package net.cubeonclient.hud.layout;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class HudSelection {
   private final Set<HudPosition> selected = new LinkedHashSet<>();
   private double startX;
   private double startY;
   private double endX;
   private double endY;
   private boolean selecting;
   private boolean dragged;

   public boolean contains(HudPosition module) {
      return this.selected.contains(module);
   }

   public int size() {
      return this.selected.size();
   }

   public void retain(List<? extends HudPosition> modules) {
      this.selected.retainAll(modules);
   }

   public HudPosition first() {
      return this.selected.isEmpty() ? null : this.selected.iterator().next();
   }

   public void clear() {
      this.selected.clear();
      this.selecting = false;
   }

   public void select(HudPosition module) {
      this.selected.clear();
      if (module != null) {
         this.selected.add(module);
      }
   }

   public void begin(double x, double y) {
      this.startX = this.endX = x;
      this.startY = this.endY = y;
      this.selecting = true;
      this.dragged = false;
   }

   public boolean isSelecting() {
      return this.selecting;
   }

   public boolean wasDragged() {
      return this.dragged;
   }

   public void update(double x, double y, List<? extends HudPosition> modules) {
      this.endX = x;
      this.endY = y;
      if (!(Math.hypot(x - this.startX, y - this.startY) < 4.0) || this.dragged) {
         this.dragged = true;
         this.selected.clear();
         int[] rect = this.rectangle();

         for (HudPosition module : modules) {
            int[] b = module.getHudBounds();
            if (b[0] < rect[0] + rect[2] && b[0] + b[2] > rect[0] && b[1] < rect[1] + rect[3] && b[1] + b[3] > rect[1]) {
               this.selected.add(module);
            }
         }
      }
   }

   public void end() {
      this.selecting = false;
   }

   public int[] rectangle() {
      return new int[]{
         (int)Math.min(this.startX, this.endX),
         (int)Math.min(this.startY, this.endY),
         (int)Math.abs(this.endX - this.startX),
         (int)Math.abs(this.endY - this.startY)
      };
   }

   public HudPosition next(List<? extends HudPosition> modules) {
      if (modules.isEmpty()) {
         this.clear();
         return null;
      }

      HudPosition last = null;

      for (HudPosition module : this.selected) {
         last = module;
      }

      HudPosition next = modules.get((modules.indexOf(last) + 1) % modules.size());
      this.select(next);
      return next;
   }

   public void move(int dx, int dy, int width, int height) {
      int minX = Integer.MIN_VALUE;
      int maxX = Integer.MAX_VALUE;
      int minY = Integer.MIN_VALUE;
      int maxY = Integer.MAX_VALUE;

      for (HudPosition module : this.selected) {
         int[] b = module.getHudBounds();
         minX = Math.max(minX, -b[0]);
         minY = Math.max(minY, -b[1]);
         maxX = Math.min(maxX, width - b[0] - b[2]);
         maxY = Math.min(maxY, height - b[1] - b[3]);
      }

      dx = minX <= maxX ? Math.max(minX, Math.min(maxX, dx)) : 0;
      dy = minY <= maxY ? Math.max(minY, Math.min(maxY, dy)) : 0;
      if (dx != 0 || dy != 0) {
         for (HudPosition module : this.selected) {
            module.setHudPosition(module.getHudX() + dx, module.getHudY() + dy);
         }
      }
   }

   public void resetSize() {
      for (HudPosition module : this.selected) {
         if (!module.usesDefaultHudPosition()) {
            int x = module.getHudX();
            int y = module.getHudY();
            module.setHudPosition(x, y);
         }

         module.resetHudScale();
      }
   }
}
