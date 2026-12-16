package net.cubeonclient.hud.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class SettingsText {
   private SettingsText() {
   }

   public static String fit(String text, int width, ToIntFunction<String> measure) {
      if (measure.applyAsInt(text) <= width) {
         return text;
      }

      String end = "...";
      int length = text.length();

      while (length > 0 && measure.applyAsInt(text.substring(0, length) + end) > width) {
         length = text.offsetByCodePoints(length, -1);
      }

      return measure.applyAsInt(end) <= width ? text.substring(0, length) + end : "";
   }

   public static List<String> wrap(String text, int width, ToIntFunction<String> measure) {
      List<String> lines = new ArrayList<>();
      String line = "";

      for (String word : text.split("\\s+")) {
         if (!word.isEmpty()) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && measure.applyAsInt(next) > width) {
               lines.add(line);
               line = "";
            }

            line = line.isEmpty() ? fit(word, width, measure) : line + " " + word;
         }
      }

      if (!line.isEmpty()) {
         lines.add(line);
      }

      return lines;
   }
}
