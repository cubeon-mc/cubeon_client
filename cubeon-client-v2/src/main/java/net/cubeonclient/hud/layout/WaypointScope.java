package net.cubeonclient.hud.layout;

import java.util.Locale;

public final class WaypointScope {
   private static final String REALM = "|realm:";

   private WaypointScope() {
   }

   public static String server(String address, String profile) {
      String base = "server:" + address.toLowerCase(Locale.ROOT);
      String name = profile == null ? "" : profile.trim().toLowerCase(Locale.ROOT);
      return name.isEmpty() ? base : base + "|realm:" + name;
   }

   public static boolean belongs(String saved, String current, String legacy) {
      return saved == null
         ? current != null && !current.contains("|realm:") && !current.contains("|auto:") && !current.contains("|visit:")
         : saved.equals(current) || legacy != null && saved.equals(legacy);
   }
}
