package net.cubeonclient.hud.render;

import net.cubeonclient.hud.gui.Fx;
import java.util.Locale;

public final class Theme {
   public static final int PRIMARY = 0xFF46BA34;
   public static final int PRIMARY_LIGHT = 0xFF46BA34;
   public static final int PRIMARY_DARK = 0xFF2BAF00;
   public static final int PRIMARY_GLOW = 0x4046BA34;
   public static final int PRIMARY_BUTTON_START = 0xDC244D1D;
   public static final int PRIMARY_BUTTON_END = 0xBD1A3116;
   public static final int PRIMARY_BUTTON_HOVER_START = 0xE1357029;
   public static final int PRIMARY_BUTTON_HOVER_END = 0xD82A5121;
   public static final int PRIMARY_BUTTON_BORDER = 0x9046BA34;
   public static final int PRIMARY_BUTTON_HOVER_BORDER = 0xC85FD24B;
   public static final int PRIMARY_BUTTON_HIGHLIGHT = 788529151;
   public static final int PRIMARY_BUTTON_HOVER_HIGHLIGHT = 956301311;
   public static final int ACCENT = 0xFF46BA34;
   public static final int BACKGROUND = 0xA00A0D0B;
   public static final int BACKGROUND_LIGHT = 0xA0131711;
   public static final int BACKGROUND_DARK = 0xB00A0D0B;
   public static final int BACKGROUND_PANEL = 0xA0131711;
   public static final int SURFACE = 0xFF131711;
   public static final int SURFACE_LIGHT = 0xFF1A2015;
   public static final int SURFACE_HOVER = 0xFF253020;
   public static final int TEXT = -1;
   public static final int TEXT_SECONDARY = -2236963;
   public static final int TEXT_TERTIARY = -6052957;
   public static final int TEXT_DISABLED = -9934744;
   public static final int TEXT_HIGHLIGHT = 0xFF46BA34;
   public static final int TEXT_SUCCESS = -11870592;
   public static final int TEXT_ERROR = -38037;
   public static final int SUCCESS = -11870592;
   public static final int WARNING = 0xFF46BA34;
   public static final int ERROR = -38037;
   public static final int CARD_BACKGROUND = 0xA0131711;
   public static final int CARD_BACKGROUND_HOVER = -1340203490;
   public static final int BUTTON_NORMAL = 0xA0131711;
   public static final int BUTTON_HOVER = -1339677146;
   public static final int BUTTON_PRESSED = -1877074402;
   public static final int TOGGLE_OFF = 0xFF39422F;
   public static final int TOGGLE_OFF_HANDLE = -6052957;
   public static final int TOGGLE_ON = 0xFF46BA34;
   public static final int TOGGLE_ON_HANDLE = -1;
   public static final int SLIDER_TRACK = -434760170;
   public static final int SLIDER_FILL = 0xFF46BA34;
   public static final int SLIDER_HANDLE = -1;
   public static final int BORDER = 0xFF39422F;
   public static final int BORDER_LIGHT = 0xFF617857;
   public static final int SCROLLBAR = 0xFF39422F;
   public static final int SCROLLBAR_THUMB = -9934744;
   public static final int SCROLLBAR_THUMB_HOVER = 0xFF46BA34;
   public static final int CATEGORY_HUD = 0xFF46BA34;
   public static final int CATEGORY_RENDER = -6596170;
   public static final int CATEGORY_UTILITY = 0xFF46BA34;

   private Theme() {
   }

   public static int sliderTrack(Theme.RectangleRenderer renderer, int x, int y, int width, int height, double progress) {
      renderer.fill(x, y, width, height, -434760170);
      int filledWidth = (int)(width * Math.max(0.0, Math.min(1.0, progress)));
      if (filledWidth > 0) {
         renderer.fill(x, y, filledWidth, height, 0xFF46BA34);
      }

      return filledWidth;
   }

   public static void primaryButton(Theme.RectangleRenderer renderer, int x, int y, int w, int h, boolean hovered) {
      if (w >= 3 && h >= 3) {
         int start = hovered ? 0xE1357029 : 0xDC244D1D;
         int end = hovered ? 0xD82A5121 : 0xBD1A3116;
         int border = hovered ? 0xC85FD24B : 0x9046BA34;
         renderer.fill(x + 1, y + h, w - 2, 2, hovered ? Fx.alpha(Fx.GREEN, 56) : Fx.alpha(Fx.GREEN, 38));
         int stepX = Math.max(1, (w - 2 + 31) / 32);
         int stepY = Math.max(1, (h - 2 + 15) / 16);

         for (int dy = 1; dy < h - 1; dy += stepY) {
            for (int dx = 1; dx < w - 1; dx += stepX) {
               float t = (float)(dx + dy - 2) / Math.max(1, w + h - 6);
               renderer.fill(x + dx, y + dy, Math.min(stepX, w - 1 - dx), Math.min(stepY, h - 1 - dy), blend(start, end, t));
            }
         }

         renderer.fill(x, y, w, 1, border);
         renderer.fill(x, y + h - 1, w, 1, border);
         renderer.fill(x, y + 1, 1, h - 2, border);
         renderer.fill(x + w - 1, y + 1, 1, h - 2, border);
         renderer.fill(x + 1, y + 1, w - 2, 1, hovered ? 956301311 : 788529151);
      }
   }

   public static int withAlpha(int color, int alpha) {
      return color & 16777215 | Math.max(0, Math.min(255, alpha)) << 24;
   }

   public static int blend(int color1, int color2, float ratio) {
      ratio = Math.max(0.0F, Math.min(1.0F, ratio));
      int a1 = color1 >> 24 & 0xFF;
      int r1 = color1 >> 16 & 0xFF;
      int g1 = color1 >> 8 & 0xFF;
      int b1 = color1 & 0xFF;
      int a2 = color2 >> 24 & 0xFF;
      int r2 = color2 >> 16 & 0xFF;
      int g2 = color2 >> 8 & 0xFF;
      int b2 = color2 & 0xFF;
      int a = (int)(a1 + (a2 - a1) * ratio);
      int r = (int)(r1 + (r2 - r1) * ratio);
      int g = (int)(g1 + (g2 - g1) * ratio);
      int b = (int)(b1 + (b2 - b1) * ratio);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static int lighten(int color, float amount) {
      return blend(color, -1, amount);
   }

   public static int darken(int color, float amount) {
      return blend(color, -16777216, amount);
   }

   public static int getCategoryColor(String categoryId) {
      return switch (categoryId.toLowerCase(Locale.ROOT)) {
         case "hud" -> 0xFF46BA34;
         case "render" -> -6596170;
         case "utility" -> 0xFF46BA34;
         default -> 0xFF46BA34;
      };
   }

   public static String formatSettingName(String name) {
      if (name != null && !name.isEmpty()) {
         String result = name.replace("_", " ");
         StringBuilder formatted = new StringBuilder();

         for (int i = 0; i < result.length(); i++) {
            char c = result.charAt(i);
            if (i > 0
               && Character.isUpperCase(c)
               && !Character.isSpaceChar(result.charAt(i - 1))
               && (Character.isLowerCase(result.charAt(i - 1)) || i + 1 < result.length() && Character.isLowerCase(result.charAt(i + 1)))) {
               formatted.append(' ');
            }

            formatted.append(c);
         }

         String[] words = formatted.toString().trim().split("\\s+");
         StringBuilder titleCase = new StringBuilder();

         for (int i = 0; i < words.length; i++) {
            if (i > 0) {
               titleCase.append(" ");
            }

            String word = words[i];
            if (!word.isEmpty()) {
               titleCase.append(Character.toUpperCase(word.charAt(0)));
               if (word.length() > 1) {
                  titleCase.append(word.substring(1));
               }
            }
         }

         return titleCase.toString();
      } else {
         return name;
      }
   }

   @FunctionalInterface
   public interface RectangleRenderer {
      void fill(int var1, int var2, int var3, int var4, int var5);
   }
}
