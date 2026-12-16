package net.cubeonclient.hud.layout;

public final class ServerAddress {
   public static final String FALLBACK = "cubeon.play";

   private ServerAddress() {
   }

   public static String display(String address) {
      if (address == null || address.isBlank()) {
         return FALLBACK;
      }

      String value = address.trim();
      return !value.endsWith(":25565") || value.indexOf(58) != value.lastIndexOf(58) && (!value.startsWith("[") || value.indexOf(93) != value.length() - 7)
         ? value
         : value.substring(0, value.length() - 6);
   }
}
