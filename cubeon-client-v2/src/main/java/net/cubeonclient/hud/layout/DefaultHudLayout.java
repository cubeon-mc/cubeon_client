package net.cubeonclient.hud.layout;

public final class DefaultHudLayout {
   private static final String[] TOP_RIGHT = new String[]{"Memory", "Clock", "DayCounter", "ServerInfo", "Block Overlay"};
   private static int bossRows;
   private static final long NOTE_NANOS = 500000000L;
   private static int sidebarLines;
   private static float sidebarScale;
   private static long sidebarAt;
   private static boolean sidebarNoted;
   private static int armorStrip;
   private static long armorStripAt;
   private static boolean armorStripNoted;

   public static void setBossRows(int rows) {
      bossRows = Math.max(0, rows);
   }

   public static void noteSidebar(int lines, float scale) {
      sidebarLines = Math.max(0, lines);
      sidebarScale = Math.max(0.0F, scale);
      sidebarAt = System.nanoTime();
      sidebarNoted = true;
   }

   static int sidebarBottom(int height) {
      if (!sidebarNoted) {
         return 0;
      } else if (System.nanoTime() - sidebarAt > 500000000L) {
         sidebarNoted = false;
         return 0;
      } else {
         return sidebarLines == 0 ? 0 : Math.round(height / 2.0F + (3 * sidebarLines + 2) * sidebarScale);
      }
   }

   public static void noteArmorStrip(int pixelHeight) {
      armorStrip = Math.max(0, pixelHeight);
      armorStripAt = System.nanoTime();
      armorStripNoted = true;
   }

   static int armorStrip() {
      if (!armorStripNoted) {
         return 0;
      } else if (System.nanoTime() - armorStripAt > 500000000L) {
         armorStripNoted = false;
         return 0;
      } else {
         return armorStrip;
      }
   }

   private DefaultHudLayout() {
   }

   public static boolean hasPosition(String name) {
      switch (name) {
         case "FPS":
         case "PingDisplay":
         case "Memory":
         case "Coordinates":
         case "Biome":
         case "SpeedHUD":
         case "DirectionHUD":
         case "Clock":
         case "DayCounter":
         case "ServerInfo":
         case "ServerTPS":
         case "PackDisplay":
         case "Keystrokes":
         case "CPSCounter":
         case "ComboCounter":
         case "ArmorHUD":
         case "Saturation":
         case "PotionHUD":
         case "ArrayList":
         case "ScoreboardMod":
         case "Notifications":
         case "ToolWarning":
         case "Sprint":
         case "ToggleSneak":
         case "Block Overlay":
         case "DamageIndicator":
            return true;
         default:
            return false;
      }
   }

   public static float scale(int width, int height) {
      return Math.max(0.5F, Math.min(1.5F, Math.min(width / 1280.0F, height / 720.0F)));
   }

   public static int[] position(String name, int width, int height, int elementWidth, int elementHeight, float guiScale) {
      float scale = scale(width, height);
      int gap = Math.max(4, Math.round(6.0F * scale));
      int margin = gap * 2;
      int x = margin;
      int y = margin;
      int row = Math.round(17.0F * scale);
      int counterBottom = margin + row * 2 + gap;
      int bottomSafe = height - Math.round(64.0F * guiScale) - gap;
      if (!"FPS".equals(name) && !"ComboCounter".equals(name)) {
         if ("ServerTPS".equals(name) || "PingDisplay".equals(name)) {
            x += Math.round(164.0F * scale) + gap;
            if ("ServerTPS".equals(name)) {
               y += row + gap;
            }
         } else if ("DirectionHUD".equals(name)) {
            x = (width - elementWidth) / 2;
            y = topCenterY(height, guiScale, margin, gap);
         } else if ("PotionHUD".equals(name)) {
            y = counterBottom + gap * 2;
         } else if ("ArrayList".equals(name)) {
            x = margin + Math.round(180.0F * scale) + gap * 2;
            y = counterBottom + gap * 2;
         } else if ("ScoreboardMod".equals(name)) {
            x = width - margin - elementWidth;
            y = height / 2 - elementHeight * 2 / 3;
         } else if ("Keystrokes".equals(name) || "CPSCounter".equals(name)) {
            int chatHeight = Math.round(130.0F * guiScale);
            y = height - chatHeight - margin - row;
            if ("Keystrokes".equals(name)) {
               y -= elementHeight + gap;
            }
         } else if ("Coordinates".equals(name) || "Biome".equals(name) || "SpeedHUD".equals(name) || "Sprint".equals(name) || "ToggleSneak".equals(name)) {
            x = width / 2 + Math.round(40.0F * scale) - elementWidth;
            y = bottomSafe - row - gap - elementHeight;
            if ("Biome".equals(name)) {
               y = bottomSafe - elementHeight;
            }

            if ("SpeedHUD".equals(name) || "Sprint".equals(name) || "ToggleSneak".equals(name)) {
               x = width / 2 + Math.round(40.0F * scale) + gap;
               y = bottomSafe - row - gap - Math.round(39.0F * scale);
               if (!"SpeedHUD".equals(name)) {
                  y += row + gap;
               }

               if ("ToggleSneak".equals(name)) {
                  y += row + gap;
               }
            }
         } else if ("PackDisplay".equals(name) || "Notifications".equals(name)) {
            x = width - margin - elementWidth;
            y = height - margin - Math.round(86.0F * scale) - gap - elementHeight;
            if ("Notifications".equals(name)) {
               x -= Math.round(180.0F * scale) + gap;
            }
         } else if ("ArmorHUD".equals(name)) {
            x = width - margin - elementWidth;
            y = height - margin - elementHeight;
         } else if ("Saturation".equals(name)) {
            x = width / 2 + Math.round(10.0F * guiScale);
            y = bottomSafe - Math.round(56.0F * scale) - gap * 3 - elementHeight;
         } else if ("ToolWarning".equals(name)) {
            x = width - margin - Math.round(180.0F * scale) - gap - elementWidth;
            y = height - margin - elementHeight;
         } else if ("DamageIndicator".equals(name)) {
            x = margin;
            y = counterBottom + gap * 3 + Math.round(86.0F * scale);
         } else {
            for (String previous : TOP_RIGHT) {
               if (previous.equals(name)) {
                  break;
               }

               y += Math.round(("ServerInfo".equals(previous) ? 28 : 17) * scale) + gap;
            }

            x = width - margin - elementWidth;
         }
      } else if ("ComboCounter".equals(name)) {
         y += row + gap;
      }

      return point(x, y, width, height, elementWidth, elementHeight, margin);
   }

   private static int[] point(int x, int y, int width, int height, int w, int h, int margin) {
      return new int[]{Math.max(margin, Math.min(x, width - margin - w)), Math.max(margin, Math.min(y, height - margin - h))};
   }

   static int topCenterY(int height, float guiScale, int margin, int gap) {
      return bossRows == 0 ? margin : Math.min(height / 3, Math.round((12 + bossRows * 19) * guiScale)) + gap;
   }
}
