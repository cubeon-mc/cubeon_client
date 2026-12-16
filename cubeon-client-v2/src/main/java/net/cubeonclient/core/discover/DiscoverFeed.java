package net.cubeonclient.core.discover;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.cubeonclient.core.net.HttpDeadline;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoverFeed {
   public static final String DEFAULT_URL = "https://mc-servers.gg/api/servers";
   public static final int MAX_SERVERS = 100;
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Discover");
   private static final int MAX_BYTES = 524288;
   private static final int MAX_NAME = 40;
   private static final long KEEP_NANOS = TimeUnit.MINUTES.toNanos(5L);
   private static final long REFRESH_NANOS = TimeUnit.SECONDS.toNanos(20L);
   private static final Pattern SLUG = Pattern.compile("^[a-z0-9-]{1,64}$");
   private static final Pattern PORT = Pattern.compile("^\\d{1,5}$");
   private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
   private static final Pattern NAME = Pattern.compile("^(?=.{4,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]{0,61}[a-z0-9]$");
   private static final List<String> LOCAL_ENDINGS = List.of(".localhost", ".local", ".lan", ".internal", ".home.arpa", ".localdomain");
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "CubeOnClient-Discover");
      thread.setDaemon(true);
      return thread;
   });
   private static DiscoverFeed shared;
   private static final int MAX_RANK = 1000000;
   private static final int MAX_PLAYERS = 10000000;
   private final URI uri;
   private final LongSupplier clock;
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NEVER).build();
   private final Object lock = new Object();
   private List<DiscoverFeed.Server> kept;
   private long keptAt;
   private CompletableFuture<DiscoverFeed.Listing> running;
   volatile Duration deadline = Duration.ofSeconds(20L);

   public DiscoverFeed(String url) {
      this(url, System::nanoTime);
   }

   DiscoverFeed(String url, LongSupplier clock) {
      this.uri = URI.create(url);
      this.clock = clock;
   }

   public static synchronized DiscoverFeed shared() {
      if (shared == null) {
         shared = new DiscoverFeed(System.getProperty("cubeonclient.discover.url", "https://mc-servers.gg/api/servers"));
      }

      return shared;
   }

   public CompletableFuture<DiscoverFeed.Listing> load(boolean refresh) {
      synchronized (this.lock) {
         if (this.running != null) {
            return this.running;
         }

         if (this.kept != null && this.clock.getAsLong() - this.keptAt < (refresh ? REFRESH_NANOS : KEEP_NANOS)) {
            return CompletableFuture.completedFuture(new DiscoverFeed.Listing(this.kept, false));
         }

         CompletableFuture<DiscoverFeed.Listing> started = new CompletableFuture<>();
         this.running = started;
         WORKER.execute(() -> {
            DiscoverFeed.Listing result = this.fetch();
            synchronized (this.lock) {
               this.running = null;
            }

            started.complete(result);
         });
         return started;
      }
   }

   private DiscoverFeed.Listing fetch() {
      try {
         List<DiscoverFeed.Server> servers = parse(this.download());
         synchronized (this.lock) {
            this.kept = servers;
            this.keptAt = this.clock.getAsLong();
         }

         return new DiscoverFeed.Listing(servers, false);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      } catch (Exception unavailable) {
         LOGGER.warn("Server list not available: {}", unavailable.toString());
      }

      synchronized (this.lock) {
         return this.kept != null ? new DiscoverFeed.Listing(this.kept, false) : new DiscoverFeed.Listing(List.of(), true);
      }
   }

   private String download() throws IOException, InterruptedException {
      HttpRequest request = HttpRequest.newBuilder(this.uri)
         .timeout(Duration.ofSeconds(8L))
         .header("Accept", "application/json")
         .header("User-Agent", "CubeOnClient")
         .GET()
         .build();
      HttpResponse<byte[]> response = HttpDeadline.send(this.http, request, HttpDeadline.upTo(524288), this.deadline);
      if (response.statusCode() != 200) {
         throw new IOException("status " + response.statusCode());
      } else {
         byte[] bytes = response.body();
         if (bytes.length > 524288) {
            throw new IOException("answer too large");
         } else {
            return new String(bytes, StandardCharsets.UTF_8);
         }
      }
   }

   public static List<DiscoverFeed.Server> parse(String json) {
      JsonElement root;
      try {
         root = JsonParser.parseString(json);
      } catch (RuntimeException broken) {
         throw new IllegalArgumentException("not JSON");
      }

      JsonElement list = root != null && root.isJsonObject() ? root.getAsJsonObject().get("servers") : null;
      if (list != null && list.isJsonArray()) {
         List<DiscoverFeed.Server> servers = new ArrayList<>();
         Set<String> seen = new HashSet<>();

         for (JsonElement item : list.getAsJsonArray()) {
            if (servers.size() >= 100) {
               break;
            }

            if (item.isJsonObject()) {
               JsonObject entry = item.getAsJsonObject();
               String address = text(entry, "address").trim().toLowerCase(Locale.ROOT);
               if (validAddress(address) && seen.add(address)) {
                  String name = cleanName(text(entry, "name"));
                  String slug = text(entry, "slug");
                  servers.add(
                     new DiscoverFeed.Server(
                        SLUG.matcher(slug).matches() ? slug : "",
                        name.isEmpty() ? address : name,
                        address,
                        flag(entry, "featured"),
                        flag(entry, "cracked"),
                        number(entry, "rank", 1, 1000000, 0),
                        number(entry, "players", 0, 10000000, -1)
                     )
                  );
               }
            }
         }

         return List.copyOf(servers);
      } else {
         throw new IllegalArgumentException("no server list in the answer");
      }
   }

   public static List<DiscoverFeed.Server> arrange(List<DiscoverFeed.Server> servers, boolean crackedAccount) {
      if (!crackedAccount) {
         return servers;
      }

      List<DiscoverFeed.Server> arranged = new ArrayList<>(servers.size());

      for (DiscoverFeed.Server server : servers) {
         if (server.cracked()) {
            arranged.add(server);
         }
      }

      for (DiscoverFeed.Server server : servers) {
         if (!server.cracked()) {
            arranged.add(server);
         }
      }

      return List.copyOf(arranged);
   }

   public static boolean validAddress(String address) {
      if (address != null && !address.isEmpty() && address.length() <= 260) {
         String host = address;
         int colon = address.lastIndexOf(58);
         if (colon >= 0) {
            String port = address.substring(colon + 1);
            if (!PORT.matcher(port).matches()) {
               return false;
            }

            int number = Integer.parseInt(port);
            if (number < 1 || number > 65535) {
               return false;
            }

            host = address.substring(0, colon);
         }

         Matcher ip = IPV4.matcher(host);
         if (ip.matches()) {
            return publicIpv4(Integer.parseInt(ip.group(1)), Integer.parseInt(ip.group(2)), Integer.parseInt(ip.group(3)), Integer.parseInt(ip.group(4)));
         }

         if (!NAME.matcher(host).matches()) {
            return false;
         }

         for (String ending : LOCAL_ENDINGS) {
            if (host.endsWith(ending)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean publicIpv4(int a, int b, int c, int d) {
      if (a > 255 || b > 255 || c > 255 || d > 255) {
         return false;
      } else if (a == 0 || a == 10 || a == 127 || a >= 224) {
         return false;
      } else if (a == 169 && b == 254) {
         return false;
      } else if (a == 172 && b >= 16 && b <= 31) {
         return false;
      } else {
         return a == 192 && b == 168 ? false : a != 100 || b < 64 || b > 127;
      }
   }

   public static String cleanName(String raw) {
      if (raw == null) {
         return "";
      }

      StringBuilder out = new StringBuilder();
      boolean space = false;
      boolean code = false;
      int kept = 0;
      int i = 0;

      while (i < raw.length() && kept < 40) {
         int point = raw.codePointAt(i);
         i += Character.charCount(point);
         if (code) {
            code = false;
         } else if (point == 167) {
            code = true;
         } else if (!Character.isWhitespace(point) && !Character.isSpaceChar(point)) {
            int type = Character.getType(point);
            if (type != 15 && type != 16 && type != 18 && type != 19 && type != 0) {
               if (space) {
                  out.append(' ');
                  kept++;
                  space = false;
                  if (kept >= 40) {
                     break;
                  }
               }

               out.appendCodePoint(point);
               kept++;
            }
         } else {
            space = out.length() > 0;
         }
      }

      return out.toString();
   }

   private static String text(JsonObject entry, String key) {
      JsonElement value = entry.get(key);
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
   }

   private static boolean flag(JsonObject entry, String key) {
      JsonElement value = entry.get(key);
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
   }

   private static int number(JsonObject entry, String key, int least, int most, int otherwise) {
      JsonElement value = entry.get(key);
      if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
         double number;
         try {
            number = value.getAsDouble();
         } catch (NumberFormatException unreadable) {
            return otherwise;
         }

         return number == Math.rint(number) && !(number < least) && !(number > most) ? (int)number : otherwise;
      } else {
         return otherwise;
      }
   }

   public record Listing(List<DiscoverFeed.Server> servers, boolean failed) {
   }

   public record Server(String slug, String name, String address, boolean featured, boolean cracked, int rank, int players) {
   }
}
