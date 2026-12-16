package net.cubeonclient.core.account;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class LauncherAccounts {
   private static final Gson GSON = new Gson();
   private final int port;
   private final String capability;

   public static Executor accountWorker() {
      return LauncherAccounts.AccountWorkers.POOL;
   }

   public static UUID appearanceIdentity(UUID requested, UUID localEntity, UUID account) {
      return requested != null && account != null && requested.equals(localEntity) ? account : requested;
   }

   public static String switchFailureMessage(Throwable failure) {
      return failure instanceof LauncherAccounts.AccountRequestFailure ? failure.getMessage() : "Account switch failed - check the launcher and retry";
   }

   private static String accountFailureMessage(String code) {
      if ("MICROSOFT_REAUTH_REQUIRED".equals(code)) {
         return "Sign in to this Microsoft account again in the launcher";
      } else if ("MICROSOFT_OWNERSHIP_MISMATCH".equals(code)) {
         return "Microsoft profile mismatch - sign in again in the launcher";
      } else if ("MICROSOFT_PROFILE_UNAVAILABLE".equals(code)) {
         return "Microsoft profile unavailable - check connection and retry";
      } else {
         return "ACCOUNT_REQUEST_TIMEOUT".equals(code)
            ? "Account verification timed out - check connection and retry"
            : "Account request rejected - check the launcher";
      }
   }

   LauncherAccounts(int port, String capability) {
      this.port = port;
      this.capability = capability;
   }

   public static LauncherAccounts fromEnvironment() {
      String port = System.getenv("CUBEONCLIENT_ACCOUNT_PORT");
      String capability = System.getenv("CUBEONCLIENT_ACCOUNT_CAPABILITY");
      if (port != null && port.matches("[0-9]{1,5}") && capability != null && capability.matches("[A-Za-z0-9_-]{43}")) {
         int number = Integer.parseInt(port);
         if (number >= 1 && number <= 65535) {
            return new LauncherAccounts(number, capability);
         } else {
            throw new IllegalStateException("Invalid launcher account endpoint");
         }
      } else {
         throw new IllegalStateException("Launch this game from CubeOnClient to switch accounts");
      }
   }

   public List<LauncherAccounts.Account> list() throws IOException {
      LauncherAccounts.AccountList response = this.request("/v1/accounts", LauncherAccounts.AccountList.class, null, 5000);
      if (response != null && response.accounts != null && response.accounts.size() <= 256) {
         for (LauncherAccounts.Account account : response.accounts) {
            if (account == null || !validId(account.id) || account.username == null || account.uuid == null) {
               throw new IOException("Invalid launcher account list");
            }
         }

         return Collections.unmodifiableList(new ArrayList<>(response.accounts));
      } else {
         throw new IOException("Invalid launcher account list");
      }
   }

   private static UUID savedAccountUuid(String value) {
      if (value != null && value.matches("[0-9a-fA-F]{32}")) {
         value = value.substring(0, 8)
            + "-"
            + value.substring(8, 12)
            + "-"
            + value.substring(12, 16)
            + "-"
            + value.substring(16, 20)
            + "-"
            + value.substring(20);
      }

      if (value != null && value.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
         return UUID.fromString(value);
      } else {
         throw new IllegalArgumentException("Invalid saved account UUID");
      }
   }

   public LauncherAccounts.HudGrant appearance(UUID identity) throws IOException {
      LauncherAccounts.HudGrant grant = this.request("/v1/appearance/" + identity, LauncherAccounts.HudGrant.class, null, 15000);
      if (grant != null
         && identity.toString().equals(grant.uuid)
         && "bootstrap".equals(grant.state)
         && grant.bootstrapToken != null
         && !grant.bootstrapToken.isEmpty()
         && Instant.parse(grant.bootstrapExpiresAt).isAfter(Instant.now())) {
         return grant;
      } else {
         throw new IOException("Invalid appearance recovery grant");
      }
   }

   public LauncherAccounts.Grant select(LauncherAccounts.Account account) throws IOException {
      if (account != null && validId(account.id)) {
         LauncherAccounts.Grant grant = this.request("/v1/select/" + account.id, LauncherAccounts.Grant.class);

         try {
            if (grant != null
               && account.id.equals(grant.accountId)
               && account.accountType.equals(grant.accountType)
               && savedAccountUuid(account.uuid).equals(UUID.fromString(grant.uuid))
               && grant.username != null
               && grant.username.matches("[A-Za-z0-9_]{1,16}")
               && grant.accessToken != null
               && !grant.accessToken.trim().isEmpty()
               && grant.expiresAt > Instant.now().getEpochSecond() + 30L
               && grant.switchTicket != null
               && UUID.fromString(grant.switchTicket).toString().equals(grant.switchTicket)) {
               if ("OFFLINE".equals(grant.accountType)) {
                  UUID offline = UUID.nameUUIDFromBytes(("OfflinePlayer:" + grant.username).getBytes(StandardCharsets.UTF_8));
                  if (!offline.toString().equals(grant.uuid) || !offline.toString().replace("-", "").equals(grant.accessToken)) {
                     throw new IllegalArgumentException();
                  }
               } else if (!"MICROSOFT".equals(grant.accountType)) {
                  throw new IllegalArgumentException();
               }

               URL base = URI.create(grant.apiBaseUrl).toURL();
               if (("https".equals(base.getProtocol()) || "http".equals(base.getProtocol()) && "127.0.0.1".equals(base.getHost()))
                  && base.getUserInfo() == null
                  && base.getQuery() == null
                  && base.getRef() == null) {
                  return grant;
               } else {
                  throw new IllegalArgumentException();
               }
            } else {
               throw new IllegalArgumentException();
            }
         } catch (Exception invalid) {
            throw new IOException("Launcher returned an invalid or expired account grant");
         }
      } else {
         throw new IOException("Invalid saved account ID");
      }
   }

   public void installLocalIdentity(LauncherAccounts.Grant grant, Runnable install) {
      synchronized (grant) {
         if (!grant.consumed && !grant.localCommitted) {
            install.run();
            grant.localCommitted = true;
         } else {
            throw new IllegalStateException("Switch already consumed");
         }
      }
   }

   public LauncherAccounts.HudGrant commit(LauncherAccounts.Grant grant) throws IOException {
      synchronized (grant) {
         if (!grant.localCommitted || grant.consumed) {
            throw new IOException("Local identity has not committed");
         }

         grant.consumed = true;
      }

      LauncherAccounts.HudGrant hud = this.request("/v1/commit", LauncherAccounts.HudGrant.class, grant.switchTicket);

      try {
         if (hud != null && grant.uuid.equals(hud.uuid) && grant.apiBaseUrl.equals(hud.apiBaseUrl)) {
            if ("bootstrap".equals(hud.state)) {
               if (hud.bootstrapToken == null || hud.bootstrapToken.trim().isEmpty() || !Instant.parse(hud.bootstrapExpiresAt).isAfter(Instant.now())) {
                  throw new IllegalArgumentException();
               }
            } else if (!"guest".equals(hud.state)) {
               throw new IllegalArgumentException();
            }

            return hud;
         } else {
            throw new IllegalArgumentException();
         }
      } catch (RuntimeException invalid) {
         throw new IOException("Invalid committed HUD grant");
      }
   }

   public void cancel(LauncherAccounts.Grant grant) throws IOException {
      synchronized (grant) {
         if (grant.consumed || grant.localCommitted) {
            return;
         }

         grant.consumed = true;
      }

      this.request("/v1/cancel", Object.class, grant.switchTicket);
   }

   private static boolean validId(String value) {
      return value != null && value.matches("[A-Za-z0-9_-]{1,128}");
   }

   private <T> T request(String path, Class<T> type) throws IOException {
      return this.request(path, type, null);
   }

   private <T> T request(String path, Class<T> type, String ticket) throws IOException {
      return this.request(path, type, ticket, 95000);
   }

   private <T> T request(String path, Class<T> type, String ticket, int readTimeout) throws IOException {
      HttpURLConnection connection = (HttpURLConnection)URI.create("http://127.0.0.1:" + this.port + path).toURL().openConnection(Proxy.NO_PROXY);

      try {
         connection.setConnectTimeout(3000);
         connection.setReadTimeout(readTimeout);
         connection.setInstanceFollowRedirects(false);
         connection.setUseCaches(false);
         connection.setRequestMethod("POST");
         connection.setRequestProperty("Authorization", "Bearer " + this.capability);
         if (ticket != null) {
            connection.setRequestProperty("X-CubeOnClient-Switch", ticket);
         }

         connection.setDoOutput(true);
         connection.setFixedLengthStreamingMode(0);
         connection.getOutputStream().close();
         int status = connection.getResponseCode();
         if (status == 200) {
            try (InputStream input = connection.getInputStream()) {
               ByteArrayOutputStream output = new ByteArrayOutputStream();
               byte[] buffer = new byte[4096];

               int count;
               while ((count = input.read(buffer)) != -1) {
                  if (output.size() + count > 262144) {
                     throw new IOException("Launcher response is too large");
                  }

                  output.write(buffer, 0, count);
               }

               return (T)GSON.fromJson(new String(output.toByteArray(), StandardCharsets.UTF_8), type);
            } catch (RuntimeException invalid) {
               throw new IOException("Invalid launcher response");
            }
         } else {
            if (status == 403 && connection.getErrorStream() != null) {
               try {
                  InputStream input = connection.getErrorStream();

                  try {
                     ByteArrayOutputStream error = new ByteArrayOutputStream();
                     byte[] buffer = new byte[256];

                     int count;
                     while ((count = input.read(buffer)) != -1) {
                        if (error.size() + count > 2048) {
                           throw new IOException("Invalid account error response");
                        }

                        error.write(buffer, 0, count);
                     }

                     JsonObject body = (JsonObject)GSON.fromJson(new String(error.toByteArray(), StandardCharsets.UTF_8), JsonObject.class);
                     throw new LauncherAccounts.AccountRequestFailure(accountFailureMessage(SocialModel.text(body, "code")));
                  } catch (Throwable var28) {
                     if (input != null) {
                        try {
                           input.close();
                        } catch (Throwable var26) {
                           var28.addSuppressed(var26);
                        }
                     }

                     throw var28;
                  }
               } catch (RuntimeException var29) {
               }
            }

            throw new IOException("Account request rejected; check the launcher");
         }
      } finally {
         connection.disconnect();
      }
   }

   public static final class Account {
      public String id;
      public String username;
      public String uuid;
      public String accountType;
   }

   private static final class AccountList {
      List<LauncherAccounts.Account> accounts;
   }

   private static final class AccountRequestFailure extends IOException {
      private static final long serialVersionUID = 1L;

      AccountRequestFailure(String message) {
         super(message);
      }
   }

   private static final class AccountWorkers {
      static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(2, 2, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), task -> {
         Thread thread = new Thread(task, "CubeOnClient-Account-Call");
         thread.setDaemon(true);
         return thread;
      });

      static {
         POOL.allowCoreThreadTimeOut(true);
      }
   }

   public static final class Grant {
      public String accountId;
      public String accountType;
      public String username;
      public String uuid;
      public String accessToken;
      public long expiresAt;
      public String apiBaseUrl;
      public String switchTicket;
      private transient boolean localCommitted;
      private transient boolean consumed;
   }

   public static final class HudGrant {
      public String state;
      public String uuid;
      public String apiBaseUrl;
      public String reason;
      public String bootstrapToken;
      public String bootstrapExpiresAt;
   }

}
