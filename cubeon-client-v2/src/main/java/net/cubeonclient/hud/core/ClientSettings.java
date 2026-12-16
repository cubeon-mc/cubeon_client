package net.cubeonclient.hud.core;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.cubeonclient.hud.gui.FxRows;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;

public final class ClientSettings extends Module {
   private static ClientSettings shared;
   private String clash;
   private final int[] clashKeys = new int[3];
   private long clashAt;
   private int keyboardIndex = -1;
   private boolean capturingKey;

   public static ClientSettings shared() {
      if (shared == null) {
         shared = new ClientSettings();
         return shared;
      } else {
         shared.readStored();
         FxRows.forget(shared.getSettings());
         return shared;
      }
   }

   private void readStored() {
      KeyMapping[] shortcuts = KeybindManager.getInstance().clientShortcuts();

      for (Setting<?> setting : this.getSettings()) {
         if (setting instanceof BooleanSetting flag) {
            flag.reset();
            flag.setValue(ClientPreferences.flag(flag.getName(), flag.getValue()));
         } else if (setting instanceof NumberSetting number) {
            number.reset();
            number.setValue(ClientPreferences.number(number.getName(), number.getValue(), number.getMin(), number.getMax()));
         } else if (setting instanceof KeybindSetting key) {
            int i = Integer.parseInt(key.getName().substring("client_shortcut_".length()));
            key.setKey(KeybindManager.codeOf(shortcuts[i]));
         }
      }

      this.keyboardIndex = -1;
      this.capturingKey = false;
   }

   public ClientSettings() {
      super("ClientSettings", "Client Settings", "Configure the Cubeon Client menu and shortcuts", Category.UTILITY);
      this.number("menu_scale", "Makes this menu bigger or smaller.", 1.2, 0.75, 1.2, 0.05);
      this.flag("menu_blur", "Blurs the game behind the menu. The strength is the game's own Menu Background Blur.", true);
      this.number("menu_dim", "How much the game behind the menu is darkened.", 40.0, 0.0, 80.0, 5.0);
      this.flag("menu_background", "Shows blurred version artwork inside the menu.", true);
      this.flag("menu_sounds", "Plays a quiet click when you press something in the menu.", true);
      this.flag("tooltips", "Shows a short explanation when the mouse rests on a mod or a setting.", true);
      this.flag("show_in_chat", "Keep the HUD visible while you type in chat.", true);
      this.flag("show_in_inventory", "Keep the HUD visible while an inventory is open.", true);
      this.flag("alignment_guides", "Shows guide lines and lines HUD items up with each other while you drag.", true);
      this.flag("snapping", "Dragged HUD items jump to a grid.", false);
      this.number("snap_distance", "Grid size.", 10.0, 5.0, 50.0, 5.0);
      KeyMapping[] shortcuts = KeybindManager.getInstance().clientShortcuts();
      String[] labels = {"Open menu", "Toggle FPS", "Toggle fullbright", "Friends & Chat", "Emotes"};
      String[] does = {"Opens and closes the Cubeon Client menu.", "Shows or hides the FPS counter.",
            "Switches Fullbright on or off.", "Opens Cubeon Friends & Chat while playing.",
            "Opens the classic emote wheel while playing."};

      for (int i = 0; i < shortcuts.length; i++) {
         KeyMapping binding = shortcuts[i];
         KeybindSetting setting = this.register(new KeybindSetting("client_shortcut_" + i, does[i], binding.getDefaultKey().getValue()));
         setting.setDisplayName(labels[i]);
         setting.setKey(KeybindManager.codeOf(binding));
      }

      this.flag("background_fps", "Save power when you tab out.", false);
      this.number("background_fps_limit", "Highest FPS while you are tabbed out.", 30.0, 5.0, 120.0, 5.0);
   }

   private void flag(String name, String description, boolean fallback) {
      String shown = name.equals("show_discord_banner") ? "Shows the Link your Discord card on the CubeOnClient title screen." : description;
      BooleanSetting setting = this.register(new BooleanSetting(name, description, fallback));
      setting.setValue(ClientPreferences.flag(name, fallback));
   }

   private void number(String name, String description, double fallback, double min, double max, double step) {
      NumberSetting setting = this.register(new NumberSetting(name, description, fallback, min, max, step));
      setting.setValue(ClientPreferences.number(name, fallback, min, max));
   }

   public void savePreferences() {
      KeyMapping[] shortcuts = KeybindManager.getInstance().clientShortcuts();
      boolean keysChanged = false;

      for (Setting<?> setting : this.getSettings()) {
         if (setting instanceof KeybindSetting) {
            int i = Integer.parseInt(setting.getName().substring("client_shortcut_".length()));
            int key = ((KeybindSetting)setting).getKey();
            if (i == 0 && key == 0) {
               key = KeybindManager.defaultCodeOf(shortcuts[i]);
               ((KeybindSetting)setting).setKey(key);
            }

            if (KeybindManager.codeOf(shortcuts[i]) != key) {
               KeybindManager.bind(shortcuts[i], key);
               keysChanged = true;
            }
         } else {
            ClientPreferences.set(setting.getName(), setting.getValue());
         }
      }

      ModuleManager manager = ModuleManager.getInstance();
      if (manager != null) {
         manager.requestPreferencesSave(keysChanged);
      } else {
         if (keysChanged) {
            mc.options.save();
         }

         ClientPreferences.save();
      }
   }

   public String conflicts() {
      KeyMapping[] shortcuts = KeybindManager.getInstance().clientShortcuts();
      long now = System.nanoTime();
      boolean same = this.clash != null && shortcuts.length == this.clashKeys.length && now - this.clashAt < 250000000L;

      for (int i = 0; i < shortcuts.length && i < this.clashKeys.length; i++) {
         int key = KeybindManager.codeOf(shortcuts[i]);
         if (key != this.clashKeys[i]) {
            this.clashKeys[i] = key;
            same = false;
         }
      }

      if (!same) {
         this.clash = this.findClash(shortcuts);
         this.clashAt = now;
      }

      return this.clash;
   }

   private String findClash(KeyMapping[] shortcuts) {
      for (KeyMapping binding : shortcuts) {
         if (KeyMappingHelper.getBoundKeyOf(binding).getValue() > 0) {
            for (KeyMapping other : mc.options.keyMappings) {
               if (other != binding && KeyMappingHelper.getBoundKeyOf(binding).equals(KeyMappingHelper.getBoundKeyOf(other))) {
                  return "Same key twice: " + this.keyLabel(binding, shortcuts) + " / " + this.keyLabel(other, shortcuts);
               }
            }
         }
      }

      return "No client shortcut conflicts";
   }

   private String keyLabel(KeyMapping binding, KeyMapping[] shortcuts) {
      for (int i = 0; i < shortcuts.length; i++) {
         Setting<?> row = shortcuts[i] == binding ? this.getSetting("client_shortcut_" + i) : null;
         if (row != null) {
            return FxRows.label(row.getName(), row.getDisplayName());
         }
      }

      return I18n.get(binding.getName(), new Object[0]);
   }

   public int keyboardIndex() {
      return this.keyboardIndex;
   }

   public boolean keyboard(int key, String action, boolean shift) {
      if (this.capturingKey) {
         if (!action.equals("cancel")) {
            ((KeybindSetting)this.getSettings().get(this.keyboardIndex)).setKey(key);
         }

         this.capturingKey = false;
         this.savePreferences();
         return true;
      } else if (!action.equals("next") && !action.equals("previous")) {
         if (this.keyboardIndex < 0) {
            return false;
         }

         Setting<?> setting = this.getSettings().get(this.keyboardIndex);
         if (action.equals("activate") && setting instanceof KeybindSetting) {
            this.capturingKey = true;
            return true;
         }

         if (!action.equals("activate") && !action.equals("increase") && !action.equals("decrease")) {
            return false;
         }

         if (setting instanceof BooleanSetting value) {
            value.setValue(!value.getValue());
         } else if (setting instanceof NumberSetting value) {
            value.setValue(value.getValue() + (action.equals("decrease") ? -1 : 1) * value.getStep());
         }

         this.savePreferences();
         return true;
      } else {
         int direction = !action.equals("previous") && !shift ? 1 : -1;
         this.keyboardIndex = Math.floorMod(this.keyboardIndex + direction, this.getSettings().size());
         return true;
      }
   }

   public String keyboardHint() {
      return this.capturingKey ? "Press a key (Escape cancels)" : "Tab: select / Enter: edit / Left-Right: adjust / R: reset";
   }
}
