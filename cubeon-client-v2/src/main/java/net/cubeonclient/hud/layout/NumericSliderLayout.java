package net.cubeonclient.hud.layout;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class NumericSliderLayout {
   public static String format(double value) {
      return BigDecimal.valueOf(value).round(new MathContext(12)).stripTrailingZeros().toPlainString();
   }

   public static String format(double value, double step) {
      int decimals = Math.max(2, BigDecimal.valueOf(step).stripTrailingZeros().scale());
      return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
   }

   public static int compactTrackX(int width) {
      return width / 2;
   }

   public static int compactTrackWidth(int width, int valueWidth) {
      return Math.max(12, width - compactTrackX(width) - Math.max(40, valueWidth) - 28);
   }

   private NumericSliderLayout() {
   }
}
