package net.cubeonclient.hud.launcher;

import net.cubeonclient.hud.gui.Fx;
public final class LauncherTheme {
   public static final int OVERLAY = 1376389644;
   public static final int TEXT = -1;
   public static final int TEXT_SECONDARY = -7829368;
   public static final int BUTTON_BG = Fx.alpha(Fx.CARD, 217);
   public static final int BUTTON_HOVER = Fx.alpha(Fx.CHIP_HOVER, 229);
   public static final int QUIT_BG = 1721111572;
   public static final int QUIT_HOVER = -2134368738;
   public static final int ICON_BG = Fx.PANEL;
   public static final int ICON_HOVER = Fx.CARD;
   public static final int SHADOW = 1073741824;
   public static final int BADGE_RED = -1096636;

   private LauncherTheme() {
   }

   public static int withAlpha(int color, int alpha) {
      return color & 16777215 | (alpha & 0xFF) << 24;
   }

   public static int blend(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int aa = a >> 24 & 0xFF;
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >> 24 & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
   }
}
