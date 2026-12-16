package net.cubeonclient.hud.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.ModuleManager;

public final class FxPrefs {
   private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("cubeon-client");
   private static final Path FILE = DIR.resolve("menu.json");
   private static final Path PRESET_DIR = DIR.resolve("presets");
   private static final Path OWN_SETUP_FILE = DIR.resolve("before-preset.json");
   private static final String CUSTOM = "custom:";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean loaded;
   private static boolean showPreview = true;
   private static String activePreset = "";
   private static int activeSignature;
   private static int activeShape;
   private static int presetPlaces;
   private static boolean changedSincePreset;
   private static int presetsVersion;
   private static final List<String> customPresets = new ArrayList<>();

   private FxPrefs() {
   }

   public static boolean showPreview() {
      load();
      return showPreview;
   }

   public static void setShowPreview(boolean value) {
      load();
      showPreview = value;
      save();
   }

   public static List<String> customPresets() {
      load();
      return List.copyOf(customPresets);
   }

   public static int presetsVersion() {
      load();
      return presetsVersion;
   }

   public static String activePreset() {
      load();
      return activePreset;
   }

   public static boolean changedSincePreset() {
      load();
      if (activePreset.isEmpty()) {
         return false;
      }

      ModuleManager manager = ModuleManager.getInstance();
      return changedSincePreset || manager != null && manager.setupSignature() != activeSignature;
   }

   public static void setupChanged() {
      load();
      if (!activePreset.isEmpty() && !changedSincePreset) {
         changedSincePreset = true;
         save();
      }
   }

   public static boolean turnPresetOn(String id) {
      load();
      ModuleManager manager = CubeOnClientMod.getInstance().getModuleManager();
      boolean putAside = false;

      try {
         String ownPreset = id.startsWith("custom:") ? Files.readString(presetFile(id.substring("custom:".length()))) : null;
         if (activePreset.isEmpty() || !Files.exists(OWN_SETUP_FILE)) {
            manager.saveConfig();
            ModuleManager.writeAtomically(OWN_SETUP_FILE, Files.readString(manager.getConfigPath()), null);
            putAside = true;
         }

         if (ownPreset != null) {
            ModuleManager.writeAtomically(manager.getConfigPath(), ownPreset, null);
            manager.loadConfig();
         } else {
            manager.applyHudPreset(id);
         }

         markActive(id);
         save();
         return true;
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not turn on preset {}", id, e);
         if (putAside) {
            bringBackOwnSetup(manager);
         }

         return false;
      }
   }

   public static boolean turnPresetOff() {
      load();
      if (!activePreset.isEmpty() && bringBackOwnSetup(CubeOnClientMod.getInstance().getModuleManager())) {
         markActive("");
         save();
         return true;
      } else {
         return false;
      }
   }

   public static void presetsReset() {
      load();
      dropOwnSetup();
      markActive("");
      save();
   }

   private static boolean bringBackOwnSetup(ModuleManager manager) {
      try {
         if (Files.exists(OWN_SETUP_FILE)) {
            ModuleManager.writeAtomically(manager.getConfigPath(), Files.readString(OWN_SETUP_FILE), null);
            manager.loadConfig();
            Files.deleteIfExists(OWN_SETUP_FILE);
         }

         return true;
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not bring back the setup from before the preset", e);
         return false;
      }
   }

   private static void dropOwnSetup() {
      try {
         Files.deleteIfExists(OWN_SETUP_FILE);
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not remove the setup from before the preset", e);
      }
   }

   public static void afterStartUp(ModuleManager manager) {
      load();
      if (manager != null && !activePreset.isEmpty()) {
         boolean write = false;
         boolean untouched = !changedSincePreset;
         if (presetPlaces < 1) {
            presetPlaces = 1;
            write = true;
            if (untouched && !activePreset.startsWith("custom:") && manager.resetOldPresetPlaces(activePreset)) {
               activeSignature = manager.setupSignature();
               activeShape = manager.setupShape();
            }
         }

         int shape = manager.setupShape();
         if (untouched && activeShape != shape) {
            activeSignature = manager.setupSignature();
            activeShape = shape;
            write = true;
         }

         if (write) {
            save();
         }
      }
   }

   private static void markActive(String id) {
      ModuleManager manager = ModuleManager.getInstance();
      activePreset = id == null ? "" : id;
      activeSignature = !activePreset.isEmpty() && manager != null ? manager.setupSignature() : 0;
      activeShape = !activePreset.isEmpty() && manager != null ? manager.setupShape() : 0;
      presetPlaces = 1;
      changedSincePreset = false;
   }

   public static String saveCustomPreset() {
      load();
      int n = 1;

      while (customPresets.contains("My preset " + n)) {
         n++;
      }

      String name = "My preset " + n;
      if (writePreset(name)) {
         customPresets.add(name);
         presetsVersion++;
         markSaved(name);
      }

      return name;
   }

   public static boolean overwriteCustomPreset(String name) {
      load();
      if (!writePreset(name)) {
         return false;
      }

      markSaved(name);
      return true;
   }

   private static void markSaved(String name) {
      if (activePreset.isEmpty()) {
         dropOwnSetup();
      }

      markActive(customId(name));
      save();
   }

   public static void deleteCustomPreset(String name) {
      load();
      if (activePreset.equals(customId(name))) {
         turnPresetOff();
      }

      customPresets.remove(name);
      presetsVersion++;

      try {
         Files.deleteIfExists(presetFile(name));
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not delete preset {}", name, e);
      }

      save();
   }

   public static String customId(String name) {
      return "custom:" + name;
   }

   private static boolean writePreset(String name) {
      try {
         ModuleManager manager = CubeOnClientMod.getInstance().getModuleManager();
         manager.saveConfig();
         ModuleManager.writeAtomically(presetFile(name), Files.readString(manager.getConfigPath()), null);
         return true;
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not save preset {}", name, e);
         return false;
      }
   }

   private static Path presetFile(String name) {
      return PRESET_DIR.resolve(name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + ".json");
   }

   private static synchronized void load() {
      if (!loaded) {
         loaded = true;
         if (Files.exists(FILE)) {
            JsonObject root;
            try {
               root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            } catch (Exception var8) {
               Exception e = var8;
               Path broken = FILE.resolveSibling(FILE.getFileName() + ".broken-" + System.currentTimeMillis());

               try {
                  Files.move(FILE, broken);
                  CubeOnClientMod.LOGGER.warn("Could not read menu settings; kept as {}, using defaults", broken.getFileName(), e);
               } catch (Exception moveError) {
                  CubeOnClientMod.LOGGER.warn("Could not read menu settings; using defaults", var8);
               }

               return;
            }

            try {
               showPreview = bool(root, "showPreview", showPreview);
            } catch (RuntimeException e) {
               CubeOnClientMod.LOGGER.warn("Bad showPreview in the menu settings", e);
            }

            try {
               if (root.has("activePreset") && root.has("activeSignature")) {
                  String preset = root.get("activePreset").getAsString();
                  int signature = root.get("activeSignature").getAsInt();
                  boolean changed = bool(root, "changedSincePreset", false);
                  activePreset = preset;
                  activeSignature = signature;
                  changedSincePreset = changed;
               }
            } catch (RuntimeException e) {
               CubeOnClientMod.LOGGER.warn("Bad active preset in the menu settings", e);
            }

            try {
               activeShape = root.has("activeShape") ? root.get("activeShape").getAsInt() : 0;
               presetPlaces = root.has("presetPlaces") ? root.get("presetPlaces").getAsInt() : 0;
            } catch (RuntimeException e) {
               CubeOnClientMod.LOGGER.warn("Bad preset version in the menu settings", e);
            }

            try {
               if (root.has("customPresets")) {
                  for (JsonElement name : root.getAsJsonArray("customPresets")) {
                     if (name.isJsonPrimitive()) {
                        customPresets.add(name.getAsString());
                     }
                  }
               }
            } catch (RuntimeException e) {
               CubeOnClientMod.LOGGER.warn("Bad preset list in the menu settings", e);
            }
         }
      }
   }

   private static boolean bool(JsonObject root, String key, boolean fallback) {
      return root.has(key) ? root.get(key).getAsBoolean() : fallback;
   }

   private static synchronized void save() {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("showPreview", showPreview);
         root.addProperty("activePreset", activePreset);
         root.addProperty("activeSignature", activeSignature);
         root.addProperty("changedSincePreset", changedSincePreset);
         root.addProperty("activeShape", activeShape);
         root.addProperty("presetPlaces", presetPlaces);
         JsonArray list = new JsonArray();

         for (String name : customPresets) {
            list.add(name);
         }

         root.add("customPresets", list);
         ModuleManager.writeAtomically(FILE, GSON.toJson(root), null);
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Could not save menu settings", e);
      }
   }
}
