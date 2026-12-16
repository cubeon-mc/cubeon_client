package net.cubeonclient.hud.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.cubeonclient.hud.gui.Fx;

public final class HudAlignment {
   public static final int ACTIVATE_PIXELS = 10;
   public static final int RELEASE_PIXELS = 15;
   private static final int START = 0;
   private static final int MIDDLE = 1;
   private static final int END = 2;

   private HudAlignment() {
   }

   public static void move(
      HudPosition moving,
      int x,
      int y,
      Iterable<? extends HudPosition> modules,
      int width,
      int height,
      float pixelsPerUnit,
      boolean guides,
      Set<Integer> guideX,
      Set<Integer> guideY
   ) {
      move(moving, x, y, modules, width, height, pixelsPerUnit, guides, guideX, guideY, 0);
   }

   public static void move(
      HudPosition moving,
      int x,
      int y,
      Iterable<? extends HudPosition> modules,
      int width,
      int height,
      float pixelsPerUnit,
      boolean guides,
      Set<Integer> guideX,
      Set<Integer> guideY,
      int gridSize
   ) {
      move(moving, x, y, modules, width, height, pixelsPerUnit, guides, guideX, guideY, gridSize, 10, 15);
   }

   public static void move(
      HudPosition moving,
      int x,
      int y,
      Iterable<? extends HudPosition> modules,
      int width,
      int height,
      float pixelsPerUnit,
      boolean guides,
      Set<Integer> guideX,
      Set<Integer> guideY,
      int gridSize,
      int activatePixels,
      int releasePixels
   ) {
      int[] previous = moving.getHudBounds();
      int[] bounds = HudControls.bounds(
         x, y, moving.getHudVisibleWidth(), moving.getHudVisibleHeight(), moving.getHudScale(), moving.getHudOffsetX(), moving.getHudOffsetY()
      );
      int offsetX = x - bounds[0];
      int offsetY = y - bounds[1];
      int left = clamp(bounds[0], width - bounds[2]);
      int top = clamp(bounds[1], height - bounds[3]);
      if (gridSize > 0) {
         if (left > 0 && left < width - bounds[2]) {
            left = clamp(Math.round((float)x / gridSize) * gridSize - offsetX, width - bounds[2]);
         }

         if (top > 0 && top < height - bounds[3]) {
            top = clamp(Math.round((float)y / gridSize) * gridSize - offsetY, height - bounds[3]);
         }
      }

      if (guides) {
         List<int[]> xs = new ArrayList<>();
         List<int[]> ys = new ArrayList<>();
         anchors(xs, 0, width);
         anchors(ys, 0, height);
         xs.add(new int[]{width / 2, 0, 1});
         xs.add(new int[]{width / 2, 2, 1});
         ys.add(new int[]{height / 2, 0, 1});
         ys.add(new int[]{height / 2, 2, 1});

         for (HudPosition other : modules) {
            if (other != moving) {
               int[] b = other.getHudBounds();
               anchors(xs, b[0], b[2]);
               anchors(ys, b[1], b[3]);
            }
         }

         double pixels = Math.max(1.0F, pixelsPerUnit);
         left = snap(left, previous[0], bounds[2], width, xs, pixels, guideX, activatePixels, releasePixels);
         top = snap(top, previous[1], bounds[3], height, ys, pixels, guideY, activatePixels, releasePixels);
      } else {
         guideX.clear();
         guideY.clear();
      }

      moving.setHudPosition(left + offsetX, top + offsetY);
   }

   private static void anchors(List<int[]> anchors, int start, int size) {
      anchors.add(new int[]{start, 0, 0});
      anchors.add(new int[]{start + size / 2, 1, 0});
      anchors.add(new int[]{start + size, 2, 0});
      anchors.add(new int[]{start + size, 0, 1});
      anchors.add(new int[]{start, 2, 1});
   }

   private static int part(int part, int size) {
      return part == 0 ? 0 : (part == 1 ? size / 2 : size);
   }

   private static int snap(
      int start, int previous, int size, int extent, List<int[]> targets, double pixels, Set<Integer> guides, int activatePixels, int releasePixels
   ) {
      if (start != 0 && start != Math.max(0, extent - size)) {
         boolean held = false;
         if (Math.abs(start - previous) * pixels <= releasePixels && previous >= 0 && previous <= Math.max(0, extent - size)) {
            for (int[] target : targets) {
               if (guides.contains(target[0]) && target[0] == previous + part(target[1], size)) {
                  held = true;
               }
            }
         }

         guides.clear();
         double threshold = activatePixels / pixels;
         int best = start;
         double distance = Double.MAX_VALUE;
         if (held) {
            best = previous;
         } else {
            for (int[] target : targets) {
               int candidate = target[0] - part(target[1], size);
               double delta = Math.abs(candidate - start);
               if (candidate >= 0 && candidate <= Math.max(0, extent - size) && !(delta > threshold)) {
                  double score = delta + target[2] * threshold / 2.0;
                  if (score < distance || score == distance && candidate < best) {
                     best = candidate;
                     distance = score;
                  }
               }
            }
         }

         for (int[] target : targets) {
            if (target[0] == best + part(target[1], size)) {
               guides.add(target[0]);
            }
         }

         return best;
      } else {
         guides.clear();
         guides.add(start == 0 ? 0 : extent);
         return start;
      }
   }

   public static void drawGuide(SquarePanel.Fill renderer, int position, boolean vertical, int extent) {
      for (int offset = -1; offset <= 1; offset++) {
         int color = Fx.alpha(Fx.GREEN, offset == 0 ? 180 : 135);
         renderer.rect(vertical ? position + offset : 0, vertical ? 0 : position + offset, vertical ? 1 : extent, vertical ? extent : 1, color);
      }
   }

   private static int clamp(int value, int maximum) {
      return Math.max(0, Math.min(value, Math.max(0, maximum)));
   }
}
