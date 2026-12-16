package net.cubeonclient.hud.input;

import com.google.gson.JsonObject;

public final class OwnNametagMigration {
   private OwnNametagMigration() {
   }

   public static void apply(JsonObject root, boolean forge) {
      if (root.has("ShowOwnNametag") && root.get("ShowOwnNametag").isJsonObject()) {
         JsonObject old = root.getAsJsonObject("ShowOwnNametag");
         JsonObject target = root.has("NametagIcon") ? root.getAsJsonObject("NametagIcon") : new JsonObject();
         JsonObject settings = target.has("settings") ? target.getAsJsonObject("settings") : new JsonObject();
         copy(old, "enabled", settings, "own_enabled");
         if (old.has("settings")) {
            copy(old.getAsJsonObject("settings"), "Show in Third Person", settings, "own_third_person");
            copy(old.getAsJsonObject("settings"), "Show in Inventory", settings, "own_inventory");
         }

         if (!settings.has("own_key") && old.has("keyBinding")) {
            if (forge) {
               JsonObject key = new JsonObject();
               key.add("key", old.get("keyBinding"));
               if (old.has("keyModifiers")) {
                  key.add("modifiers", old.get("keyModifiers"));
               }

               settings.add("own_key", key);
            } else {
               settings.add("own_key", old.get("keyBinding"));
               copy(old, "keyModifiers", settings, "own_modifiers");
            }
         }

         target.add("settings", settings);
         root.add("NametagIcon", target);
      }
   }

   private static void copy(JsonObject source, String from, JsonObject target, String to) {
      if (source.has(from) && !target.has(to)) {
         target.add(to, source.get(from));
      }
   }
}
