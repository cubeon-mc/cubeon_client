package net.cubeonclient.hud.core;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.cubeon.client.hud.screen.EmoteMenuScreen;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.cubeonclient.hud.gui.screens.ClickGUIScreen;
import net.cubeonclient.hud.gui.screens.SocialsScreen;
import net.cubeonclient.hud.gui.screens.WaypointsScreen;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.resources.language.I18n;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KeybindManager {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   private static KeybindManager instance;
   private KeyMapping fpsToggleKey;
   private KeyMapping fullbrightToggleKey;
   private KeyMapping clickGuiKey;
   private KeyMapping friendsKey;
   private KeyMapping emotesKey;
   private final Map<String, Boolean> customKeyStates = new HashMap<>();
   private boolean keysChecked;

   public KeybindManager() {
      instance = this;
   }

   public static KeybindManager getInstance() {
      return instance;
   }

   public KeyMapping[] clientShortcuts() {
      return new KeyMapping[]{this.clickGuiKey, this.fpsToggleKey, this.fullbrightToggleKey, this.friendsKey, this.emotesKey};
   }

   public void init() {
      this.fpsToggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cubeon-client.fps_toggle", Type.KEYBOARD, 63, Category.MISC));
      this.fullbrightToggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cubeon-client.fullbright_toggle", Type.KEYBOARD, 5, Category.MISC));
      this.clickGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cubeon-client.click_gui", Type.KEYBOARD, 229, Category.MISC));
      this.friendsKey = KeyMappingHelper.registerKeyMapping(
         new KeyMapping("key.cubeon-client.friends", Type.KEYBOARD, InputConstants.KEY_G, Category.MISC));
      this.emotesKey = KeyMappingHelper.registerKeyMapping(
         new KeyMapping("key.cubeon-client.emotes", Type.KEYBOARD, InputConstants.KEY_B, Category.MISC));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> this.handleKeybinds());
      LOGGER.info("[KeybindManager] Initialized");
   }

   private void handleKeybinds() {
      Minecraft mc = Minecraft.getInstance();
      if (!this.keysChecked && mc.options != null) {
         this.keysChecked = true;
         this.repairKeys(mc);
      }

      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         GameplayInput.beginTick();
         if (!GameplayInput.eligible()) {
            GameplayInput.suspend();
         }

         Module fpsModule = mm.getModule("fps");
         if (fpsModule != null) {
            this.adoptOwnKey(fpsModule, this.fpsToggleKey, mm);
            if (this.pressedNow("fps", codeOf(this.fpsToggleKey), 0)) {
               mm.toggleModule(fpsModule);
            }
         }

         Module fullbrightModule = mm.getModule("fullbright");
         if (fullbrightModule != null) {
            this.adoptOwnKey(fullbrightModule, this.fullbrightToggleKey, mm);
            if (this.pressedNow("fullbright", codeOf(this.fullbrightToggleKey), 0)) {
               mm.toggleModule(fullbrightModule);
            }
         }

         if (mc.gui.screen() == null && this.clickGuiKey != null && codeOf(this.clickGuiKey) == 0) {
            this.clickGuiKey.setKey(this.clickGuiKey.getDefaultKey());
            KeyMapping.resetMapping();
            mm.requestPreferencesSave(true);
            LOGGER.info("[KeybindManager] The CubeOnClient menu had no key; it has its own key again");
         }

         if (this.pressedNow("#hud-editor", codeOf(this.clickGuiKey), 0) && mc.gui.screen() == null) {
            mc.gui.setScreen(ClickGUIScreen.openFresh());
         }

         if (this.pressedNow("#cubeon-chat", codeOf(this.friendsKey), 0) && mc.gui.screen() == null && mc.level != null) {
            SocialsScreen.open(null);
         }

         if (this.pressedNow("#cubeon-emotes", codeOf(this.emotesKey), 0) && mc.gui.screen() == null && mc.player != null) {
            mc.gui.setScreen(new EmoteMenuScreen());
         }

         this.handleCustomModuleKeybinds(mm, mc);
      }
   }

   private boolean pressedNow(String id, int code, int modifiers) {
      if (code == 0) {
         this.customKeyStates.put(id, false);
         return false;
      } else {
         boolean held = GameplayInput.isKeyDown(code) && this.areModifiersMatching(modifiers);
         boolean wasDown = this.customKeyStates.getOrDefault(id, false);
         this.customKeyStates.put(id, held);
         return GameplayInput.reportsPresses(code) ? GameplayInput.pressed(code, modifiers) : held && !wasDown;
      }
   }

   public static KeyMapping mappingOf(Module module) {
      KeybindManager manager = instance;
      if (manager == null || module == null) {
         return null;
      } else if ("FPS".equals(module.getName())) {
         return manager.fpsToggleKey;
      } else {
         return "Fullbright".equals(module.getName()) ? manager.fullbrightToggleKey : null;
      }
   }

   public static int codeOf(KeyMapping mapping) {
      if (mapping == null) {
         return 0;
      } else {
         Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
         if (bound.getValue() <= 0) {
            return 0;
         } else {
            return bound.getType() == Type.MOUSE ? GameplayInput.mouseCode(bound.getValue()) : bound.getValue();
         }
      }
   }

   public static int defaultCodeOf(KeyMapping mapping) {
      if (mapping == null) {
         return 0;
      } else {
         Key key = mapping.getDefaultKey();
         if (key.getValue() <= 0) {
            return 0;
         } else {
            return key.getType() == Type.MOUSE ? GameplayInput.mouseCode(key.getValue()) : key.getValue();
         }
      }
   }

   public static void bind(KeyMapping mapping, int code) {
      if (mapping != null) {
         mapping.setKey(keyFor(code));
         KeyMapping.resetMapping();
      }
   }

   public static Key keyFor(int code) {
      if (GameplayInput.isMouseCode(code)) {
         int button = -code - 1;
         return button > 0 ? Type.MOUSE.getOrCreate(button) : InputConstants.UNKNOWN;
      } else {
         return GameplayInput.isKeyboardCode(code) ? Type.KEYBOARD.getOrCreate(code) : InputConstants.UNKNOWN;
      }
   }

   public static boolean repair(KeyMapping mapping) {
      if (mapping == null) {
         return false;
      } else {
         Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
         if (bound.getType() == Type.KEYBOARD && !bound.equals(InputConstants.UNKNOWN) && !GameplayInput.isKeyboardCode(bound.getValue())) {
            mapping.setKey(InputConstants.UNKNOWN);
            return true;
         } else {
            return false;
         }
      }
   }

   private void repairKeys(Minecraft mc) {
      boolean repaired = false;

      for (KeyMapping mapping : this.clientShortcuts()) {
         if (repair(mapping)) {
            repaired = true;
            LOGGER.warn("[KeybindManager] {} held a key the game does not have; it has no key now", mapping.getName());
         }
      }

      if (repaired) {
         KeyMapping.resetMapping();

         try {
            mc.options.save();
         } catch (RuntimeException e) {
            LOGGER.error("[KeybindManager] Failed to save the game options: {}", e.toString());
         }
      }
   }

   public static int keyOf(Module module) {
      KeyMapping mapping = mappingOf(module);
      return mapping != null ? codeOf(mapping) : module.getKeyBinding();
   }

   public static int modifiersOf(Module module) {
      return mappingOf(module) != null ? 0 : module.getKeyModifiers();
   }

   public static void setKey(Module module, int code, int modifiers) {
      KeyMapping mapping = mappingOf(module);
      if (mapping == null) {
         module.setKeyBinding(code, modifiers);
      } else {
         module.setKeyBinding(0, 0);
         bind(mapping, code);
         ModuleManager mm = ModuleManager.getInstance();
         if (mm != null) {
            mm.requestPreferencesSave(true);
         }
      }
   }

   public static void resetModuleKeys() {
      KeybindManager manager = instance;
      if (manager != null && manager.fpsToggleKey != null) {
         manager.fpsToggleKey.setKey(manager.fpsToggleKey.getDefaultKey());
         manager.fullbrightToggleKey.setKey(manager.fullbrightToggleKey.getDefaultKey());
         KeyMapping.resetMapping();
         ModuleManager mm = ModuleManager.getInstance();
         if (mm != null) {
            mm.requestPreferencesSave(true);
         }
      }
   }

   private void adoptOwnKey(Module module, KeyMapping mapping, ModuleManager mm) {
      int own = module.getKeyBinding();
      if (own != 0) {
         module.setKeyBinding(0, 0);
         bind(mapping, own);
         mm.requestPreferencesSave(true);
         mm.requestWrite();
      }
   }

   public static String sharedWith(int code, int modifiers, Object self) {
      if (code == 0) {
         return null;
      }

      KeybindManager manager = instance;
      KeyMapping own = self instanceof KeyMapping control ? control : (self instanceof Module mod ? mappingOf(mod) : null);
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         for (Module module : mm.getModules()) {
            KeyMapping mapping = mappingOf(module);
            boolean same = module == self || mapping != null && mapping == own;
            if (!same && keyOf(module) == code && modifiersShare(modifiers, modifiersOf(module))) {
               return module.getDisplayName();
            }

            if (module.isEnabled()) {
               for (Setting<?> setting : module.getSettings()) {
                  if (setting != self && setting instanceof KeybindSetting key && key.getKey() == code) {
                     return module.getDisplayName();
                  }
               }
            }
         }
      }

      if (manager != null && manager.clickGuiKey != null && manager.clickGuiKey != own && codeOf(manager.clickGuiKey) == code) {
         return "Cubeon Client menu";
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.options == null) {
         return null;
      }

      for (KeyMapping other : mc.options.keyMappings) {
         if (other != own
            && (manager == null || other != manager.clickGuiKey && other != manager.fpsToggleKey && other != manager.fullbrightToggleKey)
            && codeOf(other) == code) {
            return I18n.get(other.getName(), new Object[0]);
         }
      }

      return null;
   }

   public static String sharedNote(int code, int modifiers, Object self) {
      String other = sharedWith(code, modifiers, self);
      return other != null && !other.isEmpty() ? "Also used by " + other : "";
   }

   private static boolean modifiersShare(int a, int b) {
      return a == 0 || b == 0 || modifierKinds(a) == modifierKinds(b);
   }

   private static int modifierKinds(int modifiers) {
      return ((modifiers & 3) != 0 ? 1 : 0) | ((modifiers & 192) != 0 ? 2 : 0) | ((modifiers & 768) != 0 ? 4 : 0);
   }

   private boolean areModifiersMatching(int requiredMods) {
      return GameplayInput.modifiersHeld(requiredMods);
   }

   private void handleCustomModuleKeybinds(ModuleManager mm, Minecraft mc) {
      boolean screenOpen = mc.gui.screen() != null;

      for (Module module : mm.getModules()) {
         int keyCode = module.getKeyBinding();
         if (keyCode != 0) {
            String moduleName = module.getName().toLowerCase(Locale.ROOT);
            if (!moduleName.equals("fps") && !moduleName.equals("fullbright")) {
               boolean opensScreen = module instanceof WaypointsModule;
               if (module.isKeyHeld() && !opensScreen) {
                  boolean fullMatch = GameplayInput.isKeyDown(keyCode) && this.areModifiersMatching(module.getKeyModifiers());
                  if (fullMatch && !module.isEnabled()) {
                     module.setEnabled(true);
                  } else if (!fullMatch && module.isEnabled()) {
                     module.setEnabled(false);
                  }

                  this.customKeyStates.put(moduleName, fullMatch);
               } else {
                  boolean pressed = this.pressedNow(moduleName, keyCode, module.getKeyModifiers());
                  if (module instanceof WaypointsModule waypoints) {
                     if (!screenOpen && waypoints.isEnabled() && pressed) {
                        mc.gui.setScreen(new WaypointsScreen(waypoints));
                     }
                  } else if (!screenOpen && pressed) {
                     mm.toggleModule(module);
                  }
               }
            }
         }
      }
   }
}
