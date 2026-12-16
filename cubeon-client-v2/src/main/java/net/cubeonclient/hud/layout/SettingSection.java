package net.cubeonclient.hud.layout;

import java.util.Locale;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.Setting;

public enum SettingSection {
   GENERAL("General"),
   STYLE("Style"),
   CONTENT("Content"),
   OWN_NAMETAG("Own Nametag"),
   INTERFACE("Interface"),
   VISIBILITY("HUD Visibility"),
   EDITOR("HUD Editor"),
   KEYBINDS("Keybinds"),
   PERFORMANCE("Background Performance");

   public final String title;

   SettingSection(String title) {
      this.title = title;
   }

   public static SettingSection of(Setting<?> setting) {
      String name = setting.getName();
      if (name.startsWith("background_fps")) {
         return PERFORMANCE;
      }

      if (name.equals("menu_scale") || name.equals("tooltips") || name.equals("show_discord_banner")) {
         return INTERFACE;
      }

      if (name.equals("show_in_chat") || name.equals("show_in_inventory")) {
         return VISIBILITY;
      }

      if (name.equals("alignment_guides") || name.equals("snapping") || name.equals("snap_distance")) {
         return EDITOR;
      }

      if (name.startsWith("client_shortcut_")) {
         return KEYBINDS;
      }

      if (setting.getName().startsWith("own_")) {
         return OWN_NAMETAG;
      }

      if (setting instanceof KeybindSetting) {
         return GENERAL;
      }

      String key = setting.getName().toLowerCase(Locale.ROOT);
      return !(setting instanceof ColorSetting)
            && !key.contains("color")
            && !key.contains("background")
            && !key.contains("opacity")
            && !key.contains("shadow")
            && !key.contains("rainbow")
            && !key.contains("font")
            && !key.contains("scale")
            && !key.equals("rounded")
         ? CONTENT
         : STYLE;
   }
}
