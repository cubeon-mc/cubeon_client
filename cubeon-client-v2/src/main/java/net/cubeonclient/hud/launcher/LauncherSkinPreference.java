package net.cubeonclient.hud.launcher;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.input.ClientPreferences;

public final class LauncherSkinPreference {
   private static final String CONFIG_KEY = "cubeonClientSkinEnabled";
   private static final String PAUSE_ONLY_KEY = "vanilla_pause_menu";
   private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("cubeon-client").resolve("launcher.json");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean loaded;
   private static boolean cubeonClientSkinEnabled;

   private LauncherSkinPreference() {
   }

   public static synchronized boolean isCubeOnClientSkinEnabled() {
      load();
      return cubeonClientSkinEnabled;
   }

   public static synchronized boolean toggle() {
      load();
      return choose(!cubeonClientSkinEnabled);
   }

   public static synchronized boolean togglePause() {
      load();
      boolean shown = cubeonClientSkinEnabled && !ClientPreferences.flag("vanilla_pause_menu", false);
      return choose(!shown);
   }

   private static boolean choose(boolean cubeonClient) {
      cubeonClientSkinEnabled = cubeonClient;
      save();
      if (ClientPreferences.flag("vanilla_pause_menu", false)) {
         ClientPreferences.set("vanilla_pause_menu", false);
         ClientPreferences.save();
      }

      return cubeonClient;
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         if (Files.exists(CONFIG_PATH)) {
            try {
               JsonObject root = JsonParser.parseString(Files.readString(CONFIG_PATH)).getAsJsonObject();
               if (root.has("cubeonClientSkinEnabled") && root.get("cubeonClientSkinEnabled").isJsonPrimitive()) {
                  cubeonClientSkinEnabled = root.get("cubeonClientSkinEnabled").getAsBoolean();
               }
            } catch (Exception e) {
               CubeOnClientMod.LOGGER.warn("Failed to load the menu preference. Using Minecraft menus.", e);
               cubeonClientSkinEnabled = false;
            }
         }
      }
   }

   private static void save() {
      JsonObject root = new JsonObject();
      root.addProperty("cubeonClientSkinEnabled", cubeonClientSkinEnabled);

      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         Files.writeString(CONFIG_PATH, GSON.toJson(root));
      } catch (Exception e) {
         CubeOnClientMod.LOGGER.warn("Failed to save launcher skin preference", e);
      }
   }
}
