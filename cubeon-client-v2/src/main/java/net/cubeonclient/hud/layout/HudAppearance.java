package net.cubeonclient.hud.layout;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.Setting;

public final class HudAppearance {
   public final BooleanSetting background;
   public final ColorSetting backgroundColor;
   public final NumberSetting opacity;
   public final ColorSetting textColor;
   public final BooleanSetting textShadow;

   public static HudAppearance forModule(String name, List<Setting<?>> settings) {
      switch (name) {
         case "FPS":
         case "Coordinates":
         case "Clock":
         case "Memory":
         case "Biome":
         case "DayCounter":
            return new HudAppearance(settings, "color", "background", "background_color", "opacity", true);
         case "Block Overlay":
            return new HudAppearance(settings, "hud_text_color", "hud_background", "hud_bg_color", "hud_bg_opacity", true);
         case "Waypoints":
            return new HudAppearance(settings, "text_color", "background", "background_color", "opacity", false, -1073741824);
         case "Keystrokes":
            return new HudAppearance(settings, "text_color", "background", "normal_color", "opacity", true);
         case "ScoreboardMod":
            return new HudAppearance(settings, "text_color", "background", "background_color", "background_opacity", false);
         case "ArrayList":
         case "DirectionHUD":
         case "DamageIndicator":
            return new HudAppearance(settings, "text_color", "background", "background_color", "opacity", false);
         case "PackDisplay":
         case "ServerInfo":
         case "PingDisplay":
         case "ServerTPS":
         case "SpeedHUD":
         case "Saturation":
         case "ArmorHUD":
         case "PotionHUD":
         case "CPSCounter":
         case "ComboCounter":
         case "Notifications":
         case "ToolWarning":
            return new HudAppearance(settings, "text_color", "background", "background_color", "opacity", true);
         default:
            return null;
      }
   }

   public HudAppearance(List<Setting<?>> settings, String textKey, String backgroundKey, String colorKey, String opacityKey, boolean shadow) {
      this(settings, textKey, backgroundKey, colorKey, opacityKey, shadow, -1726605802);
   }

   private HudAppearance(List<Setting<?>> settings, String textKey, String backgroundKey, String colorKey, String opacityKey, boolean shadow, int fill) {
      this.background = setting(settings, new BooleanSetting(backgroundKey, "Show the HUD background", true));
      this.backgroundColor = setting(settings, new ColorSetting(colorKey, "HUD background color", fill >> 16 & 0xFF, fill >> 8 & 0xFF, fill & 0xFF));
      this.opacity = setting(settings, new NumberSetting(opacityKey, "Background opacity (0 = transparent, 255 = opaque)", fill >>> 24, 0.0, 255.0, 1.0));
      this.textColor = setting(settings, new ColorSetting(textKey, "HUD text color", 255, 255, 255));
      this.textShadow = setting(settings, new BooleanSetting("text_shadow", "Draw a shadow behind HUD text", shadow));
      this.background.setDisplayName("Background");
      this.backgroundColor.setDisplayName("Background Color");
      this.opacity.setDisplayName("Background Opacity");
      this.textColor.setDisplayName("Text Color");
      this.textShadow.setDisplayName("Text Shadow");
      List<Setting<?>> appearance = Arrays.asList(this.background, this.backgroundColor, this.opacity, this.textColor, this.textShadow);
      settings.removeAll(appearance);
      settings.addAll(0, appearance);
      this.visibleWhen(() -> true);
      if ("hud_background".equals(backgroundKey)) {
         this.visibleWhen(() -> enabled(settings, "show_hud"));
      } else if ("background_opacity".equals(opacityKey)) {
         this.visibleWhen(() -> !enabled(settings, "hide_scoreboard"));
         this.backgroundColor.visibleWhen(() -> !enabled(settings, "hide_scoreboard") && this.background.getValue() && enabled(settings, "custom_background"));
         this.opacity.visibleWhen(this.backgroundColor::isVisible);
         this.textColor.visibleWhen(() -> !enabled(settings, "hide_scoreboard") && !enabled(settings, "preserve_server_colors"));
         Setting<?> custom = find(settings, "custom_background");
         if (custom != null) {
            custom.visibleWhen(() -> this.background.isVisible() && this.background.getValue());
         }

         Setting<?> server = find(settings, "preserve_server_colors");
         if (server != null) {
            server.visibleWhen(this.background::isVisible);
         }
      } else if (find(settings, "color_by_usage") != null) {
         this.textColor.visibleWhen(() -> !enabled(settings, "color_by_usage"));
      } else if (find(settings, "color_by_combo") != null) {
         this.textColor.visibleWhen(() -> !enabled(settings, "color_by_combo"));
      } else if (find(settings, "color_by_durability") != null) {
         this.textColor.visibleWhen(() -> !enabled(settings, "color_by_durability"));
      } else if (find(settings, "horizontal") != null && find(settings, "show_durability") != null) {
         this.textColor.visibleWhen(() -> enabled(settings, "show_durability"));
         this.textShadow.visibleWhen(this.textColor::isVisible);
      }

      Setting<?> barColor = find(settings, "saturation_color");
      if (barColor != null) {
         barColor.visibleWhen(() -> enabled(settings, "show_bar"));
      }

      Setting<?> percent = find(settings, "show_percent");
      Setting<?> health = find(settings, "health_text");
      if (percent != null && health != null) {
         percent.visibleWhen(() -> health.isVisible() && enabled(settings, "health_text"));
      }
   }

   private static Setting<?> find(List<Setting<?>> settings, String key) {
      for (Setting<?> setting : settings) {
         if (setting.getName().equals(key)) {
            return setting;
         }
      }

      return null;
   }

   private static boolean enabled(List<Setting<?>> settings, String key) {
      Setting<?> setting = find(settings, key);
      return setting instanceof BooleanSetting && ((BooleanSetting)setting).getValue();
   }

   private static <T extends Setting<?>> T setting(List<Setting<?>> settings, T fallback) {
      for (Setting<?> existing : settings) {
         if (existing.getName().equals(fallback.getName())) {
            if (!fallback.getClass().isInstance(existing)) {
               throw new IllegalArgumentException("Incompatible appearance setting: " + fallback.getName());
            }

            return (T)existing;
         }
      }

      settings.add(fallback);
      return fallback;
   }

   public void visibleWhen(BooleanSupplier visible) {
      this.background.visibleWhen(visible);
      this.backgroundColor.visibleWhen(() -> visible.getAsBoolean() && this.background.getValue());
      this.opacity.visibleWhen(() -> visible.getAsBoolean() && this.background.getValue());
      this.textColor.visibleWhen(visible);
      this.textShadow.visibleWhen(visible);
   }

   public int textColor() {
      return this.textColor.getRGB();
   }

   public int textColor(float opacity) {
      return scaleAlpha(this.textColor(), opacity);
   }

   public static int scaleAlpha(int argb, float opacity) {
      int alpha = Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, opacity)));
      return alpha << 24 | argb & 16777215;
   }

   public static int legacyFontColor(int argb) {
      return argb >>> 24 < 4 ? argb & 16777215 | 67108864 : argb;
   }

   public int backgroundColor() {
      return Math.max(0, Math.min(255, this.opacity.getValue().intValue())) << 24 | this.backgroundColor.getRGB() & 16777215;
   }

   public boolean shadow() {
      return this.textShadow.getValue();
   }
}
