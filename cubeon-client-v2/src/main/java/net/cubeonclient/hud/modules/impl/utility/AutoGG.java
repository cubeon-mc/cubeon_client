package net.cubeonclient.hud.modules.impl.utility;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.TextSetting;
import net.minecraft.util.StringUtil;

public class AutoGG extends Module {
   private final TextSetting message = this.register(new TextSetting("message", "Message to send", "gg"));
   private final NumberSetting delay = this.register(new NumberSetting("delay", "Delay before sending (seconds)", 1.0, 0.5, 5.0, 0.5));
   private static final Pattern[] GAME_END = new Pattern[]{
      Pattern.compile("(?:victory|game over|game ended|you win|you won|you lost|winners?|top survivors)"),
      Pattern.compile("(?:the )?winners? (?:is|are)\\b.{1,48}"),
      Pattern.compile("(?:\\S+ ){1,3}(?:has|have) won(?: the (?:game|match|round))?"),
      Pattern.compile("(?:\\S+ ){1,3}won the (?:game|match|round)"),
      Pattern.compile("1st (?:place|killer)\\b.{0,48}")
   };
   private static final Pattern PLAYER_CHAT = Pattern.compile(": |^\\s*<[^>]{1,40}>|[»›>➤➜→▸]");
   private static final Pattern NAMED_RESULT = Pattern.compile(
      "(?:[^\\]\\s]{1,20}\\]\\s*)?(winners?|1st place|first place|1st killer|top killer)(?::\\s?|\\s[\\-–]\\s)\\S.{0,47}"
   );
   private static final Pattern FORMAT_CODES = Pattern.compile("§.");
   private static final Pattern EDGE_DECORATION = Pattern.compile("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$");
   private static final int MAX_LINE = 80;
   private static final int MAX_REPLY = 100;
   private static final int COOLDOWN_TICKS = 200;
   private int sendDelayTicks = -1;
   private int cooldownTicks = 0;

   public AutoGG() {
      super("AutoGG", "Automatically send GG when a game ends", Category.UTILITY);
   }

   @Override
   protected void onEnable() {
      this.sendDelayTicks = -1;
      this.cooldownTicks = 0;
   }

   public void onSystemMessage(String text) {
      if (this.cooldownTicks <= 0 && this.sendDelayTicks < 0 && text != null) {
         if (isGameEnd(text)) {
            this.sendDelayTicks = (int)(this.delay.getValue() * 20.0);
         }
      }
   }

   static boolean isGameEnd(String text) {
      String plain = FORMAT_CODES.matcher(text).replaceAll("");
      if (plain.length() <= 80 && plain.indexOf(10) < 0) {
         String line = EDGE_DECORATION.matcher(plain).replaceAll("").toLowerCase(Locale.ROOT);
         if (line.isEmpty()) {
            return false;
         }

         Matcher named = NAMED_RESULT.matcher(line);
         if (named.matches()) {
            return !isOnlinePlayer(named.group(1));
         }

         if (PLAYER_CHAT.matcher(plain).find()) {
            return false;
         }

         for (Pattern pattern : GAME_END) {
            if (pattern.matcher(line).matches()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isOnlinePlayer(String name) {
      return name.indexOf(32) < 0 && mc.getConnection() != null && mc.getConnection().getPlayerInfoIgnoreCase(name) != null;
   }

   @Override
   public void onTick() {
      if (this.isInGame()) {
         if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         }

         if (this.sendDelayTicks >= 0) {
            this.sendDelayTicks--;
            if (this.sendDelayTicks < 0) {
               this.sendGG();
            }
         }
      }
   }

   private void sendGG() {
      String text = this.message.getValue();
      if (text != null && mc.getConnection() != null) {
         text = StringUtil.filterText(text).strip();

         while (text.startsWith("/")) {
            text = text.substring(1).strip();
         }

         if (!text.isEmpty()) {
            if (text.length() > 100) {
               text = text.substring(0, 100);
            }

            mc.getConnection().sendChat(text);
            this.cooldownTicks = 200;
         }
      }
   }
}
