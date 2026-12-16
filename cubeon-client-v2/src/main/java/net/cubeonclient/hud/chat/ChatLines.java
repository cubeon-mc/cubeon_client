package net.cubeonclient.hud.chat;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.cubeonclient.hud.mixin.client.ChatHudAccessor;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChatLines {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   private static final Pattern STAMP = Pattern.compile("^\\[\\d\\d:\\d\\d\\] ");
   private static final Pattern COUNT = Pattern.compile(" \\(×(\\d+)\\)$");
   private static final long OWN_MS = 10000L;
   private static final Deque<ChatLines.Sent> SENT = new ArrayDeque<>();
   private static final Pattern SAID = Pattern.compile("[:»›>➤➜→▸]\\s");
   private static final Pattern NAME_WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final int MAX_SPEAKER_PART = 64;
   private static final Set<String> GAMES_OWN_TAGS = Set.of("System", "Not Secure", "Modified", "Chat Error");
   private static final Map<GuiMessage, Boolean> MENTIONED = new IdentityHashMap<>();
   private static int pruneAt;
   private static String meName;
   private static Pattern mePattern;
   private static Pattern startsWithMe;

   private ChatLines() {
   }

   public static void sent(String message) {
      if (message != null) {
         String text = message.trim();
         if (!text.isEmpty()) {
            synchronized (SENT) {
               SENT.addLast(new ChatLines.Sent(text, System.currentTimeMillis()));

               while (SENT.size() > 8) {
                  SENT.removeFirst();
               }
            }
         }
      }
   }

   private static boolean own(String plain, String me) {
      return ChatMessageBody.isOwnLine(plain, me, startsWithMe, ChatLines::wasRecentlySent);
   }

   private static boolean wasRecentlySent(String body) {
      long now = System.currentTimeMillis();
      synchronized (SENT) {
         for (ChatLines.Sent sent : SENT) {
            if (now - sent.at() <= 10000L && body.equals(sent.text())) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean spoken(GuiMessageSource source, String plain, String me) {
      if (source == GuiMessageSource.PLAYER) {
         return true;
      }

      if (source == GuiMessageSource.SYSTEM_CLIENT) {
         return false;
      }

      Matcher said = SAID.matcher(plain);
      if (said.find() && said.start() <= 64 && mePattern.matcher(plain).find(said.end())) {
         boolean somebody = false;

         for (Matcher word = NAME_WORD.matcher(plain.substring(0, said.start()).replaceAll("§.", "")); word.find(); somebody = true) {
            if (word.group().equalsIgnoreCase(me)) {
               return false;
            }
         }

         return somebody;
      } else {
         return false;
      }
   }

   public static Component incoming(ChatComponent hud, Component message, GuiMessageTag tag) {
      return incoming(hud, message, tag, null);
   }

   public static Component incoming(ChatComponent hud, Component message, GuiMessageTag tag, GuiMessageSource source) {
      if (message == null) {
         return null;
      }

      ChatSlide.folded(0);
      if (!gamesOwn(tag)) {
         return message;
      }

      Component text = message;

      try {
         text = WaypointLinks.marked(text);
      } catch (RuntimeException error) {
         LOGGER.warn("Chat line left without its waypoint button", error);
         text = message;
      }

      Component marked = text;

      try {
         if (ChatModule.stack() && !ChatSearch.active()) {
            text = stacked(hud, text);
         }
      } catch (RuntimeException error) {
         LOGGER.warn("Chat line left as it came", error);
         text = marked;
      }

      if (ChatModule.highlight()) {
         try {
            text = named(text, source);
         } catch (RuntimeException error) {
            LOGGER.warn("Chat line left uncoloured", error);
         }
      }

      if (ChatModule.timestamps()) {
         text = stamped(text);
      }

      return text;
   }

   private static Component named(Component text, GuiMessageSource source) {
      String me = me();
      if (me == null) {
         return text;
      }

      String plain = text.getString();
      String bare = plain(plain);
      if (mentionsMe(bare) && !own(bare, me) && spoken(source, bare, me)) {
         List<int[]> spans = new ArrayList<>();
         spansOf(mePattern, plain, spans);
         if (spans.isEmpty()) {
            return text;
         }

         spans.sort((a, b) -> Integer.compare(a[0], b[0]));
         List<int[]> merged = new ArrayList<>();

         for (int[] span : spans) {
            int[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && span[0] <= last[1]) {
               last[1] = Math.max(last[1], span[1]);
            } else {
               merged.add(new int[]{span[0], span[1]});
            }
         }

         List<ChatLines.Run> runs = new ArrayList<>();
         text.visit((style, string) -> {
            if (!string.isEmpty()) {
               runs.add(new ChatLines.Run(string, style));
            }

            return Optional.empty();
         }, Style.EMPTY);
         TextColor colour = TextColor.fromRgb(ChatModule.nameColour());
         MutableComponent out = Component.empty();
         int at = 0;

         for (ChatLines.Run run : runs) {
            int from = at;
            int to = at + run.text().length();
            int cursor = from;

            for (int[] span : merged) {
               int start = Math.max(span[0], from);
               int end = Math.min(span[1], to);
               if (start < end) {
                  if (start > cursor) {
                     out.append(cut(run, cursor - from, start - from));
                  }

                  out.append(Component.literal(run.text().substring(start - from, end - from)).setStyle(run.style().withColor(colour)));
                  cursor = end;
               }
            }

            if (cursor < to) {
               out.append(cut(run, cursor - from, run.text().length()));
            }

            at = to;
         }

         return out;
      } else {
         return text;
      }
   }

   private static void spansOf(Pattern pattern, String plain, List<int[]> into) {
      Matcher matcher = pattern.matcher(plain);

      while (matcher.find()) {
         into.add(new int[]{matcher.start(), matcher.end()});
      }
   }

   static boolean gamesOwn(GuiMessageTag tag) {
      if (tag == null) {
         return true;
      }

      String word;
      try {
         word = tag.logTag();
      } catch (RuntimeException error) {
         return true;
      }

      return word == null || GAMES_OWN_TAGS.contains(word);
   }

   private static Component stamped(Component text) {
      LocalTime now = LocalTime.now();
      String stamp = "[" + two(now.getHour()) + ":" + two(now.getMinute()) + "] ";
      return Component.empty().append(Component.literal(stamp).withStyle(ChatFormatting.DARK_GRAY)).append(text);
   }

   private static String two(int value) {
      return value < 10 ? "0" + value : String.valueOf(value);
   }

   public static String plain(Component text) {
      return plain(text.getString());
   }

   private static String plain(String string) {
      String out = STAMP.matcher(string).replaceFirst("");
      return COUNT.matcher(out).replaceFirst("");
   }

   private static Component stacked(ChatComponent hud, Component text) {
      ChatHudAccessor access = (ChatHudAccessor)hud;
      List<GuiMessage> messages = access.cubeonclient$messages();
      List<Line> visible = access.cubeonclient$visibleMessages();
      if (!messages.isEmpty() && !visible.isEmpty()) {
         GuiMessage last = messages.get(0);
         if (last != null && last.content() != null) {
            String mine = plain(text.getString());
            if (mine.isBlank()) {
               return text;
            }

            String theirs = last.content().getString();
            if (!mine.equals(plain(theirs))) {
               return text;
            }

            if (!visible.get(0).endOfEntry()) {
               return text;
            }

            int lines = 1;

            while (lines < visible.size() && !visible.get(lines).endOfEntry()) {
               lines++;
            }

            int count = 2;
            Matcher counted = COUNT.matcher(theirs);
            if (counted.find()) {
               try {
                  count = Integer.parseInt(counted.group(1)) + 1;
               } catch (NumberFormatException ignored) {
                  count = 2;
               }
            }

            messages.remove(0);

            for (int i = 0; i < lines; i++) {
               visible.remove(0);
            }

            ChatSlide.folded(lines);
            int scrolled = access.cubeonclient$scrolledLines();
            if (scrolled > 0) {
               access.cubeonclient$setScrolledLines(Math.max(0, scrolled - lines));
            }

            return Component.empty().append(text).append(Component.literal(" (×" + count + ")").withStyle(ChatFormatting.GRAY));
         } else {
            return text;
         }
      } else {
         return text;
      }
   }

   public static void arriving(ChatComponent hud, GuiMessage line) {
      if (line != null && line.content() != null) {
         if (!MENTIONED.containsKey(line)) {
            boolean mention = false;

            try {
               if (!gamesOwn(line.tag())) {
                  MENTIONED.put(line, false);
                  prune(hud);
                  return;
               }

               if (ChatModule.highlight() || ChatModule.sound()) {
                  String me = me();
                  String plain = plain(line.content());
                  mention = me != null && mentionsMe(plain) && !own(plain, me) && spoken(line.source(), plain, me);
               }
            } catch (RuntimeException error) {
               mention = false;
            }

            MENTIONED.put(line, mention);
            prune(hud);
            Minecraft client = Minecraft.getInstance();
            boolean fresh = client != null && client.gui != null && Math.abs(client.gui.hud.getGuiTicks() - line.addedTime()) <= 1;
            if (mention && fresh && ChatModule.sound()) {
               chime();
            }
         }
      }
   }

   private static void prune(ChatComponent hud) {
      int keep = Math.max(ChatModule.lines() + 64, pruneAt);
      if (MENTIONED.size() > keep) {
         Set<GuiMessage> held = Collections.newSetFromMap(new IdentityHashMap<>());
         held.addAll(((ChatHudAccessor)hud).cubeonclient$messages());
         MENTIONED.keySet().retainAll(held);
         pruneAt = MENTIONED.size() * 2;
      }
   }

   private static String me() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.getUser() != null) {
         String name = client.getUser().getName();
         if (name != null && !name.isBlank()) {
            if (!name.equals(meName)) {
               String quoted = Pattern.quote(name);
               mePattern = Pattern.compile("(?<![A-Za-z0-9_])@?" + quoted + "(?![A-Za-z0-9_])", 2);
               startsWithMe = Pattern.compile("^[\\[<]?" + quoted + "[\\]>]?(?![A-Za-z0-9_])", 2);
               meName = name;
            }

            return name;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean mentionsMe(String plain) {
      return mePattern.matcher(plain).find();
   }

   private static void chime() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.getSoundManager() != null) {
         client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 0.35F));
      }
   }

   private static MutableComponent cut(ChatLines.Run run, int from, int to) {
      String piece = run.text().substring(from, to);
      if (from > 0 && run.text().lastIndexOf(167, from - 1) >= 0) {
         piece = legacy(run.text(), from) + piece;
      }

      return Component.literal(piece).setStyle(run.style());
   }

   private static String legacy(String text, int upTo) {
      String colour = "";
      StringBuilder formats = new StringBuilder();

      for (int i = 0; i + 1 < upTo; i++) {
         if (text.charAt(i) == 167) {
            char code = Character.toLowerCase(text.charAt(i + 1));
            i++;
            if ((code < '0' || code > '9') && (code < 'a' || code > 'f') && code != 'r') {
               if (code >= 'k' && code <= 'o') {
                  formats.append('§').append(code);
               }
            } else {
               colour = code == 'r' ? "" : "§" + code;
               formats.setLength(0);
            }
         }
      }

      return colour + formats;
   }

   public static boolean click(Screen screen, double mouseX, double mouseY, int button) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.gui != null && client.player != null) {
         ChatComponent hud = client.gui.hud.getChat();
         ChatHudAccessor access = (ChatHudAccessor)hud;

         try {
            if (button == 3) {
               if (!ChatModule.rightClickCopy()) {
                  return false;
               }

               String message = messageAt(client, hud, access, mouseX, mouseY);
               if (message == null) {
                  return false;
               }

               message = message.replace(" [+ Waypoint]", "");
               client.keyboardHandler.setClipboard(message);
               client.player.sendOverlayMessage(Component.literal("Message copied").withStyle(ChatFormatting.GREEN));
               return true;
            }
         } catch (RuntimeException error) {
            LOGGER.warn("Chat click left to the game", error);
         }

         return false;
      } else {
         return false;
      }
   }

   private static String messageAt(Minecraft client, ChatComponent hud, ChatHudAccessor access, double mouseX, double mouseY) {
      int under = ChatHit.lineAt(client, hud, mouseX, mouseY);
      List<Line> visible = access.cubeonclient$visibleMessages();
      if (under >= 0 && under < visible.size()) {
         int bottom = under;

         while (bottom > 0 && !visible.get(bottom).endOfEntry()) {
            bottom--;
         }

         int top = bottom;

         while (top + 1 < visible.size() && !visible.get(top + 1).endOfEntry()) {
            top++;
         }

         StringBuilder joined = new StringBuilder();

         for (int i = top; i >= bottom; i--) {
            if (!joined.isEmpty()) {
               joined.append(' ');
            }

            joined.append(string(visible.get(i).content()));
         }

         String lines = plain(joined.toString());
         int group = 0;

         for (int i = 0; i < bottom; i++) {
            if (visible.get(i).endOfEntry()) {
               group++;
            }
         }

         List<GuiMessage> messages = access.cubeonclient$messages();
         if (group < messages.size() && messages.get(group) != null && messages.get(group).content() != null) {
            String stored = plain(messages.get(group).content());
            if (squeeze(stored).equals(squeeze(lines))) {
               return stored;
            }
         }

         return lines;
      } else {
         return null;
      }
   }

   private static String squeeze(String text) {
      return text.replaceAll("§.", "").replaceAll("\\s+", "");
   }

   private static String string(FormattedCharSequence text) {
      StringBuilder out = new StringBuilder();
      text.accept((index, style, codePoint) -> {
         out.appendCodePoint(codePoint);
         return true;
      });
      return out.toString();
   }

   private record Run(String text, Style style) {
   }

   private record Sent(String text, long at) {
   }
}
