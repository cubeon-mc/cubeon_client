package net.cubeonclient.hud.layout;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class AutomaticWaypointScope {
   private WeakReference<Object> connection = new WeakReference<>(null);
   private WeakReference<Object> world = new WeakReference<>(null);
   private String address = "";
   private String temporary;
   private String previousTitle = "";
   private String promotedFrom;
   private boolean resolved;
   private boolean mayPromote;
   private boolean usesSidebar;
   private final Set<String> sidebarServers = new HashSet<>();
   private String cachedInput;
   private String cachedKey;

   public String resolve(String server, Object network, Object level, Long seed, String sidebar) {
      String host = server.trim().toLowerCase(Locale.ROOT);
      if (!this.address.equals(host) || this.connection.get() != network || this.world.get() != level || this.temporary == null) {
         this.address = host;
         this.connection = new WeakReference<>(network);
         this.world = new WeakReference<>(level);
         this.temporary = "server:" + host + "|visit:" + UUID.randomUUID();
         this.previousTitle = "";
         this.promotedFrom = null;
         this.resolved = false;
         this.mayPromote = true;
         this.usesSidebar = this.sidebarServers.contains(host);
      }

      String title = normalize(sidebar);
      if (!title.isEmpty()) {
         this.usesSidebar = true;
         this.sidebarServers.add(host);
      }

      if (!title.isEmpty() || !this.usesSidebar && seed != null && seed != 0L) {
         String input = host + "\n" + (seed == null ? "unknown" : seed.toString()) + "\n" + title;
         if (!input.equals(this.cachedInput)) {
            this.cachedInput = input;
            this.cachedKey = "server:" + host + "|auto:1:" + digest(input);
         }

         String key = this.cachedKey;
         if (!this.resolved && this.mayPromote) {
            this.promotedFrom = this.temporary;
         }

         this.resolved = true;
         this.previousTitle = title;
         return key;
      } else {
         if (this.resolved) {
            this.temporary = "server:" + host + "|visit:" + UUID.randomUUID();
            this.resolved = false;
            this.mayPromote = false;
            this.promotedFrom = null;
         }

         this.previousTitle = title;
         return this.temporary;
      }
   }

   public String takePromotedFrom() {
      String value = this.promotedFrom;
      this.promotedFrom = null;
      return value;
   }

   public String realmName() {
      return this.previousTitle;
   }

   static String normalize(String text) {
      return text == null
         ? ""
         : Normalizer.normalize(text, Form.NFKC).replaceAll("(?i)§[0-9a-fk-orx]", "").replaceAll("[\\p{Z}\\s]+", " ").trim().toLowerCase(Locale.ROOT);
   }

   private static String digest(String text) {
      try {
         byte[] bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
         StringBuilder result = new StringBuilder();

         for (byte value : bytes) {
            result.append(String.format(Locale.ROOT, "%02x", value & 255));
         }

         return result.toString();
      } catch (NoSuchAlgorithmException impossible) {
         throw new IllegalStateException(impossible);
      }
   }
}
