package net.cubeonclient.hud.chat;

import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatMessageBody {
   private static final String PREFIX = "^\\s*(?:\\[[^\\]\\r\\n]{0,24}\\][ \\t]*){0,8}";
   private static final String SEPARATORS = "[:»›>➤➜→▸]";
   private static final Pattern HEADER = Pattern.compile(
      "^\\s*(?:\\[[^\\]\\r\\n]{0,24}\\][ \\t]*){0,8}(?:<[A-Za-z0-9_]{1,16}>[ \\t]*|[^:»›>➤➜→▸\\r\\n]{1,64}[:»›>➤➜→▸][ \\t]+)"
   );
   private static final Pattern SENDER = Pattern.compile(
      "^\\s*(?:\\[[^\\]\\r\\n]{0,24}\\][ \\t]*){0,8}(?:<([A-Za-z0-9_]{1,16})>|([A-Za-z0-9_]{1,16})[ \\t]*[:»›>➤➜→▸])"
   );

   private ChatMessageBody() {
   }

   public static String fromDisplayedLine(String line) {
      Matcher header = HEADER.matcher(line);
      return (header.find() ? line.substring(header.end()) : line).trim();
   }

   public static String explicitSender(String line) {
      Matcher sender = SENDER.matcher(line);
      if (!sender.find()) {
         return null;
      } else {
         return sender.group(1) != null ? sender.group(1) : sender.group(2);
      }
   }

   public static boolean isOwnLine(String line, String player, Pattern startsWithPlayer, Predicate<String> wasRecentlySent) {
      String text = line.trim();
      String sender = explicitSender(text);
      return sender != null ? sender.equalsIgnoreCase(player) : startsWithPlayer.matcher(text).find() || wasRecentlySent.test(fromDisplayedLine(text));
   }
}
