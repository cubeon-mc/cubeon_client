package net.cubeonclient.core.account;

import com.cubeon.client.Bridge;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

public final class SocialModel implements AutoCloseable {
   public static final int MESSAGE_LIMIT = 500;

   private final Bridge bridge;
   private final Executor worker;
   private final Executor ui;
   private Bridge.Snapshot roster = Bridge.Snapshot.DOWN;
   private Bridge.ChatView transcript;
   private long sendId;
   private boolean busy;
   private boolean closed;
   private String actionStatus = "";

   public List<JsonObject> friends = List.of();
   public List<JsonObject> results = List.of();
   public List<JsonObject> messages = List.of();
   public String selected;
   public String searched;
   public String owner = "";
   public String peerName = "";
   public String peerUsername = "";
   public boolean peerOnline;
   public String status = "";
   public String sentText;
   public String sentTo;
   public boolean older;
   public boolean unavailable = true;
   public boolean reconnecting;
   public boolean sessionExpired;
   public int revision;

   public SocialModel(Bridge bridge, Executor worker, Executor ui) {
      this.bridge = bridge;
      this.worker = worker;
      this.ui = ui;
      bridge.start();
      bridge.wake();
   }

   public void tick() {
      sessionExpired = false;
      Bridge.Snapshot snapshot = bridge.snapshot();
      if (!snapshot.equals(roster)) {
         boolean changedOwner = snapshot.launcherUp() && !owner.isEmpty() && !owner.equals(snapshot.you());
         if (changedOwner) {
            clearConversation();
            clearSearch();
            actionStatus = "";
            sessionExpired = true;
         }
         if (snapshot.launcherUp()) {
            owner = snapshot.you();
         }

         roster = snapshot;
         unavailable = !snapshot.launcherUp() || !snapshot.available() || !snapshot.claimed();
         reconnecting = !unavailable && !snapshot.connected();
         List<JsonObject> rows = new ArrayList<>();
         for (Bridge.Friend friend : snapshot.friends()) {
            rows.add(row(friend.name(), friend.displayName(), friend.minecraftUsername(), "ACCEPTED", false, friend.online(), friend.unread()));
         }
         for (Bridge.Peer request : snapshot.incoming()) {
            rows.add(row(request.name(), request.displayName(), request.minecraftUsername(), "PENDING", true, false, 0));
         }
         for (Bridge.Peer request : snapshot.outgoing()) {
            rows.add(row(request.name(), request.displayName(), request.minecraftUsername(), "PENDING", false, false, 0));
         }
         friends = List.copyOf(rows);
         if (selected != null && snapshot.launcherUp()) {
            Bridge.Friend peer = snapshot.friends().stream()
                  .filter(friend -> friend.name().equals(selected)).findFirst().orElse(null);
            if (peer == null) {
               clearConversation();
            } else {
               peerName = peer.displayName();
               peerUsername = peer.minecraftUsername();
               peerOnline = peer.online();
            }
         }
         revision++;
      }

      Bridge.ChatView chat = bridge.chat();
      if (selected != null && selected.equals(chat.peer()) && !chat.equals(transcript)) {
         if (transcript == null || !chat.messages().equals(transcript.messages())) {
            messages = chat.messages().stream().map(message -> {
               JsonObject row = new JsonObject();
               row.addProperty("text", message.text());
               row.addProperty("senderId", "out".equals(message.direction()) ? owner : selected);
               return row;
            }).toList();
            revision++;
         }
         transcript = chat;
         older = chat.older();
      }

      Bridge.ChatSent sent = bridge.chatSent();
      if (sendId != 0 && sent.id() == sendId) {
         sendId = 0;
         if (sent.result().ok() && !sessionExpired) {
            sentText = sent.text();
            sentTo = sent.peer();
            actionStatus = "";
         }
         revision++;
      }
      status = connectionStatus();
   }

   private String connectionStatus() {
      if (unavailable || reconnecting) {
         return roster.connectionLine();
      }
      if (transcript != null) {
         if (!transcript.error().isEmpty()) return transcript.error();
         if (transcript.loading()) return "Loading messages…";
         if (transcript.typing()) return peerName + " is typing…";
         if (sentText == null && !transcript.seen().isEmpty()
             && !transcript.messages().isEmpty()
             && transcript.seen().equals(transcript.messages().getLast().id())) {
            return "Seen";
         }
      }
      return actionStatus;
   }

   public String identity() {
      return roster.claimed() ? roster.youDisplayName() + "  ·  " + roster.youUid() : "";
   }

   public String emptyReason() {
      return unavailable || reconnecting ? roster.connectionLine() : "";
   }

   public boolean busy() {
      return busy;
   }

   public boolean sending() {
      return sendId != 0 || bridge.chat().sending();
   }

   public boolean select(JsonObject friend) {
      String handle = text(friend, "id");
      if (handle.isEmpty() || handle.equals(selected) || !"ACCEPTED".equals(text(friend, "status"))) return false;
      selected = handle;
      peerName = name(user(friend));
      peerUsername = text(user(friend), "minecraftUsername");
      peerOnline = flag(friend, "online");
      transcript = null;
      messages = List.of();
      older = false;
      actionStatus = "";
      bridge.openChat(handle);
      revision++;
      return true;
   }

   public static boolean validSearch(String value) {
      return value != null && value.trim().matches("[A-Za-z0-9_]{2,16}");
   }

   public boolean search(String value) {
      if (!validSearch(value)) return false;
      String query = value.trim();
      String word = query.toLowerCase(Locale.ROOT);
      boolean byId = query.matches("[0-9]{8}");
      List<JsonObject> matches = new ArrayList<>();
      for (Bridge.CubeonPlayer player : bridge.players()) {
         String username = player.minecraftUsername();
         if (byId ? query.equals(player.uid()) : username.toLowerCase(Locale.ROOT).contains(word)) {
            String target = player.uid().isEmpty() ? player.name() : player.uid();
            if (!target.equals(roster.youUid()) && !player.name().equals(owner)) {
               JsonObject result = new JsonObject();
               result.addProperty("id", target);
               result.addProperty("name", player.label());
               result.addProperty("minecraftUsername", username);
               matches.add(result);
            }
         }
      }
      if (matches.isEmpty() && query.length() >= 3 && !query.equals(roster.youUid())
          && !query.equalsIgnoreCase(roster.youMinecraftUsername())) {
         JsonObject result = new JsonObject();
         result.addProperty("id", query);
         result.addProperty("name", query);
         matches.add(result);
      }
      searched = query;
      results = List.copyOf(matches);
      bridge.wake();
      return true;
   }

   public void clearSearch() {
      searched = null;
      results = List.of();
   }

   public boolean invite(JsonObject user) {
      return action("add", text(user, "id"), () -> {
         clearSearch();
         actionStatus = "Friend request sent";
      });
   }

   public boolean respond(JsonObject friend, String operation) {
      String handle = text(friend, "id");
      return action(operation, handle, () -> {
         if ("remove".equals(operation) && handle.equals(selected)) {
            clearConversation();
         }
         actionStatus = switch (operation) {
            case "accept" -> "Friend request accepted";
            case "decline" -> "Friend request declined";
            default -> "Friendship or request removed";
         };
      });
   }

   private boolean action(String operation, String handle, Runnable success) {
      if (closed || busy || handle.isBlank()) return false;
      if (unavailable || reconnecting) {
         actionStatus = roster.connectionLine();
         return false;
      }
      busy = true;
      actionStatus = "Working…";
      String account = owner;
      worker.execute(() -> {
         Bridge.Result result = bridge.friendAction(operation, handle, account);
         ui.execute(() -> {
            busy = false;
            if (closed || !account.equals(owner)) return;
            if (result.ok()) success.run();
            else actionStatus = result.error();
            revision++;
         });
      });
      return true;
   }

   public void send(String value) {
      if (selected == null || sending() || unavailable || reconnecting || !validMessage(value)) return;
      sendId = bridge.sendChat(selected, trimMessage(value));
      actionStatus = sendId == 0 ? "Couldn't queue the message" : "Sending…";
   }

   public void view(boolean visible) {
      bridge.viewChat(selected != null && visible);
   }

   public boolean older() {
      return selected != null && bridge.olderChat();
   }

   private void clearConversation() {
      bridge.closeChat();
      selected = null;
      peerName = "";
      peerUsername = "";
      peerOnline = false;
      transcript = null;
      messages = List.of();
      older = false;
   }

   @Override
   public void close() {
      closed = true;
      clearConversation();
   }

   private static JsonObject row(String id, String label, String username, String status, boolean incoming, boolean online, int unread) {
      JsonObject user = new JsonObject();
      user.addProperty("name", label);
      user.addProperty("minecraftUsername", username);
      JsonObject row = new JsonObject();
      row.add("user", user);
      row.addProperty("id", id);
      row.addProperty("status", status);
      row.addProperty("incoming", incoming);
      row.addProperty("online", online);
      row.addProperty("unread", unread);
      return row;
   }

   public static JsonObject user(JsonObject row) {
      return row.getAsJsonObject("user");
   }

   public static String name(JsonObject row) {
      return text(row, "name");
   }

   public static String text(JsonObject row, String key) {
      return row == null || !row.has(key) || !row.get(key).isJsonPrimitive() ? "" : row.get(key).getAsString();
   }

   public static boolean flag(JsonObject row, String key) {
      return "true".equals(text(row, key));
   }

   public static String limitDraft(String text) {
      if (text == null) return "";
      int count = text.codePointCount(0, text.length());
      return count > MESSAGE_LIMIT ? text.substring(0, text.offsetByCodePoints(0, MESSAGE_LIMIT)) : text;
   }

   public static String trimMessage(String text) {
      return text == null ? "" : text.strip();
   }

   public static boolean validMessage(String text) {
      String clean = trimMessage(text);
      return !clean.isEmpty() && clean.codePointCount(0, clean.length()) <= MESSAGE_LIMIT;
   }
}
