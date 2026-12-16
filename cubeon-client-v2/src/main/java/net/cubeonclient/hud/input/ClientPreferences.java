package net.cubeonclient.hud.input;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class ClientPreferences {
   private static final Properties VALUES = new Properties();
   private static Path file;

   private ClientPreferences() {
   }

   public static void initialize(Path path) {
      file = path;
      VALUES.clear();

      try {
         if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
               VALUES.load(in);
            }
         }
      } catch (IOException | RuntimeException e) {
         VALUES.clear();
         System.err.println("[CubeOnClient] Cannot load client preferences, using defaults: " + e);
      }
   }

   public static boolean flag(String key, boolean fallback) {
      return Boolean.parseBoolean(VALUES.getProperty(key, Boolean.toString(fallback)));
   }

   public static double number(String key, double fallback, double min, double max) {
      try {
         double value = Double.parseDouble(VALUES.getProperty(key, Double.toString(fallback)));
         return !Double.isNaN(value) && !Double.isInfinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
      } catch (NumberFormatException e) {
         return fallback;
      }
   }

   public static void set(String key, Object value) {
      VALUES.setProperty(key, String.valueOf(value));
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "preferences-", ".tmp");

            try {
               try (OutputStream out = Files.newOutputStream(temp)) {
                  VALUES.store(out, "CubeOnClient client settings");
               }

               Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
               Files.deleteIfExists(temp);
            }
         } catch (IOException | RuntimeException e) {
            System.err.println("[CubeOnClient] Cannot save client preferences: " + e);
         }
      }
   }

   public static boolean guides() {
      return flag("alignment_guides", true);
   }

   public static boolean togglePauseTheme(boolean cubeonClientEnabled) {
      boolean enabled = !cubeonClientEnabled || flag("vanilla_pause_menu", false);
      set("vanilla_pause_menu", !enabled);
      save();
      return enabled;
   }

   public static boolean snap() {
      return flag("snapping", false);
   }

   public static int snapDistance() {
      return (int)number("snap_distance", 10.0, 5.0, 50.0);
   }

   public static int backgroundLimit(int vanilla, boolean focused) {
      if (!focused && flag("background_fps", false)) {
         int limit = (int)number("background_fps_limit", 30.0, 5.0, 120.0);
         return vanilla <= 0 ? limit : Math.min(vanilla, limit);
      } else {
         return vanilla;
      }
   }
}
