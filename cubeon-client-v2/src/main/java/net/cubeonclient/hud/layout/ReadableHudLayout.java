package net.cubeonclient.hud.layout;

public final class ReadableHudLayout {
   private static final int LEFT = 0;
   private static final int MIDDLE = 1;
   private static final int RIGHT = 2;
   private static final int WHOLE = 3;

   private ReadableHudLayout() {
   }

   public static float referenceScale(String name) {
      switch (name) {
         case "Keystrokes":
            return 2.5F;
         case "PackDisplay":
            return 2.0F;
         case "DamageIndicator":
            return 1.8F;
         case "Notifications":
            return 1.5F;
         case "Block Overlay":
            return 2.4F;
         default:
            return 3.0F;
      }
   }

   public static float viewportScale(int width, int height) {
      return Math.min(width / 1920.0F, height / 1080.0F);
   }

   public static float scale(String name, int width, int height, int elementWidth, int elementHeight, float guiScale) {
      int[] slot = slot(name, width, height, guiScale);
      float ratio = viewportScale(width, height);
      float roomWidth = slot[2];
      if ("ArmorHUD".equals(name) && elementWidth >= elementHeight * 2) {
         roomWidth = Math.max(roomWidth, slot[0] + slot[2] - (width / 2.0F + 91.0F * guiScale + 6.0F * ratio));
      }

      return Math.min(referenceScale(name) * ratio, Math.min(roomWidth / Math.max(1, elementWidth), (float)slot[3] / Math.max(1, elementHeight)));
   }

   public static int[] position(String name, int width, int height, int elementWidth, int elementHeight, float guiScale) {
      int[] slot = slot(name, width, height, guiScale);
      int x = slot[0];
      int y = slot[1];
      if ("DirectionHUD".equals(name)) {
         x = (width - elementWidth) / 2;
      } else if (slot[4] == 2) {
         x += slot[2] - elementWidth;
      }

      if ("ArmorHUD".equals(name) || "ToolWarning".equals(name)) {
         y += slot[3] - elementHeight;
      }

      return new int[]{Math.max(0, Math.min(x, width - elementWidth)), Math.max(0, Math.min(y, height - elementHeight))};
   }

   private static int[] slot(String name, int width, int height, float guiScale) {
      int[] rect = switch (name) {
         case "FPS" -> new int[]{15, 18, 590, 55};
         case "PingDisplay" -> new int[]{1660, 18, 242, 70};
         case "ServerTPS" -> new int[]{1350, 18, 290, 70};
         case "DirectionHUD" -> new int[]{630, 18, 660, 90};
         case "ComboCounter" -> new int[]{780, 665, 320, 55};
         case "Saturation" -> new int[]{780, 735, 255, 55};
         case "Memory" -> new int[]{15, 290, 300, 55};
         case "PotionHUD" -> new int[]{18, 350, 475, 310};
         case "Keystrokes" -> new int[]{515, 180, 240, 320};
         case "CPSCounter" -> new int[]{15, 77, 300, 55};
         case "DamageIndicator" -> new int[]{515, 615, 240, 140};
         case "Notifications" -> new int[]{515, 780, 240, 282};
         case "ArrayList" -> new int[]{780, 180, 525, 305};
         case "SpeedHUD" -> new int[]{1630, 105, 272, 55};
         case "Sprint" -> new int[]{780, 590, 250, 55};
         case "ToggleSneak" -> new int[]{1045, 590, 260, 55};
         case "Coordinates" -> new int[]{15, 136, 475, 140};
         case "Biome" -> new int[]{780, 850, 525, 48};
         case "Block Overlay" -> new int[]{18, 675, 475, 215};
         case "ToolWarning" -> new int[]{18, 915, 475, 147};
         case "ScoreboardMod" -> new int[]{1340, 180, 562, 440};
         case "ArmorHUD" -> new int[]{1690, 645, 212, 417};
         case "PackDisplay" -> new int[]{1340, 645, 325, 417};
         case "ServerInfo" -> new int[]{1340, 755, 325, 110};
         case "Clock" -> new int[]{1340, 885, 325, 60};
         case "DayCounter" -> new int[]{1340, 965, 325, 90};
         default -> new int[]{18, 18, 1884, 1044};
      };
      float ratio = viewportScale(width, height);
      int side = rect[2] > 1305 ? 3 : (rect[0] < 780 ? 0 : (rect[0] <= 1305 ? 1 : 2));
      boolean low = (side == 0 || side == 2) && rect[1] + rect[3] / 2 >= 540;
      int spareWidth = width - Math.round(1920.0F * ratio);
      int spareHeight = height - Math.round(1080.0F * ratio);
      int left = Math.round((width - 1920.0F * ratio) / 2.0F);

      for (int i = 0; i < 4; i++) {
         rect[i] = Math.max(1, Math.round(rect[i] * ratio));
      }

      if (side == 1 || side == 3) {
         rect[0] += left;
      } else if (side == 2) {
         rect[0] += spareWidth;
      }

      if (low) {
         rect[1] += spareHeight;
      }

      int compassTop = DefaultHudLayout.topCenterY(height, guiScale, Math.round(18.0F * ratio), Math.round(6.0F * ratio));
      if ("DirectionHUD".equals(name)) {
         rect[1] = compassTop;
      } else if (side == 1) {
         boolean upper = rect[1] < 500.0F * ratio;
         float origin = (upper ? 180 : 590) * ratio;
         float start = upper ? Math.max(origin, compassTop + 100.0F * ratio) : Math.max(origin, height / 2.0F + 50.0F * ratio);
         float end = upper
            ? Math.min(485.0F * ratio, height / 2.0F - 40.0F * ratio)
            : Math.min(spareHeight > 0 ? start + 225.0F * ratio : 815.0F * ratio, height - 64.0F * guiScale - 6.0F * ratio);
         float space = Math.max(1.0F, end - start) / ((upper ? 305 : 225) * ratio);
         rect[1] = Math.round(start + (rect[1] - origin) * space);
         rect[3] = Math.max(1, (int)(rect[3] * space));
      }

      int gap = Math.round(8.0F * ratio);
      if ("ArmorHUD".equals(name) || "PackDisplay".equals(name)) {
         int board = DefaultHudLayout.sidebarBottom(height);
         int push = board <= 0 ? 0 : Math.min(rect[3] / 2, board + gap - rect[1]);
         if (push > 0) {
            rect[1] += push;
            rect[3] -= push;
         }
      }

      int strip = DefaultHudLayout.armorStrip();
      if (strip > 0 && "PackDisplay".equals(name)) {
         rect[3] = Math.max(rect[3] / 2, rect[3] - strip - gap);
      } else if (strip > 0 && ("ServerInfo".equals(name) || "Clock".equals(name) || "DayCounter".equals(name))) {
         rect[1] -= Math.min(strip + gap, Math.round(125.0F * ratio));
      }

      return new int[]{rect[0], rect[1], rect[2], rect[3], side};
   }
}
