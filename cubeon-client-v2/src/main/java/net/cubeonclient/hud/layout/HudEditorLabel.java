package net.cubeonclient.hud.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class HudEditorLabel {
   public static final float SCALE = 1.5F;
   private static final int GAP = 4;

   public static List<String> lines(String name, int width, ToIntFunction<String> measure) {
      List<String> lines = new ArrayList<>();
      String line = "";

      for (String word : name.split(" ")) {
         String next = line.isEmpty() ? word : line + " " + word;
         if (!line.isEmpty() && measure.applyAsInt(next) > width) {
            lines.add(line);
            line = word;
         } else {
            line = next;
         }
      }

      lines.add(line);
      return lines;
   }

   public int[] place(int[] bounds, int textWidth, int textHeight, int[]... obstacles) {
      int x = bounds[0];
      int y = bounds[1] - 4 - textHeight;
      if (y < 0) {
         return null;
      }

      for (int[] obstacle : obstacles) {
         if (obstacle != null
            && obstacle[2] > 0
            && obstacle[3] > 0
            && x < obstacle[0] + obstacle[2]
            && x + textWidth > obstacle[0]
            && y < obstacle[1] + obstacle[3]
            && y + textHeight > obstacle[1]) {
            return null;
         }
      }

      return new int[]{x, y, textWidth, textHeight};
   }
}
