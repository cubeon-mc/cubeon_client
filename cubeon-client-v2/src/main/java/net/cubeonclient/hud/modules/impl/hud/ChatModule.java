package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.cubeonclient.hud.chat.ChatLines;
import net.cubeonclient.hud.chat.ChatSearch;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;

public class ChatModule extends Module {
   private static final int VANILLA_LINES = 100;
   private static final int LONG_LINES = 1000;
   public static final int DEFAULT_NAME_COLOUR = ClientUi.ACCENT_HI & 0xFFFFFF;
   private static ChatModule active;
   private final BooleanSetting history = this.register(new BooleanSetting("longer_history", "Keep the last 1000 chat lines instead of 100", true));
   private final BooleanSetting linger = this.register(new BooleanSetting("stay_longer", "New messages stay on screen three times as long", true));
   private final BooleanSetting smooth = this.register(new BooleanSetting("smooth", "New messages glide into place instead of jumping", true));
   private final BooleanSetting clock = this.register(new BooleanSetting("timestamps", "Show the time in front of every message", false));
   private final BooleanSetting highlight = this.register(new BooleanSetting("highlight_name", "Color your name when somebody says it", true));
   private final ColorSetting nameColour = this.register(new ColorSetting("name_color", "The color your name is drawn in", ClientUi.ACCENT_HI));
   private final BooleanSetting sound = this.register(new BooleanSetting("mention_sound", "Play a soft sound when somebody says your name", false));
   private final BooleanSetting copy = this.register(new BooleanSetting("right_click_copy", "Right-click a message to copy it", true));
   private final BooleanSetting stack = this.register(new BooleanSetting("stack_repeats", "A repeated message becomes one line with a count", true));
   private final BooleanSetting search = this.register(new BooleanSetting("search", "A search box above the chat while it is open", true));

   public ChatModule() {
      super("Chat", "Longer history, your name stands out, right-click copies, search", Category.HUD);
      active = this;
      this.setEnabled(true);
      this.history.setDisplayName("Longer history");
      this.linger.setDisplayName("Messages stay longer");
      this.smooth.setDisplayName("Smooth chat");
      this.clock.setDisplayName("Timestamps");
      this.highlight.setDisplayName("Highlight my name");
      this.nameColour.setDisplayName("Name color");
      this.nameColour.visibleWhen(this.highlight::isEnabled);
      this.sound.setDisplayName("Sound on mention");
      this.copy.setDisplayName("Right-click to copy");
      this.stack.setDisplayName("Stack repeated lines");
      this.search.setDisplayName("Search in chat");
      ClientSendMessageEvents.CHAT.register(ChatLines::sent);
      ChatSearch.install();
   }

   @Override
   public boolean isHudVisible() {
      return false;
   }

   private static boolean on() {
      return active != null && active.isEnabled();
   }

   public static int lines() {
      return on() && active.history.isEnabled() ? 1000 : 100;
   }

   public static int linger() {
      return on() && active.linger.isEnabled() ? 3 : 1;
   }

   public static boolean smooth() {
      return on() && active.smooth.isEnabled();
   }

   public static boolean timestamps() {
      return on() && active.clock.isEnabled();
   }

   public static boolean highlight() {
      return on() && active.highlight.isEnabled();
   }

   public static int nameColour() {
      return active == null ? DEFAULT_NAME_COLOUR : active.nameColour.getRGB() & 0xFFFFFF;
   }

   public static boolean sound() {
      return on() && active.sound.isEnabled();
   }

   public static boolean rightClickCopy() {
      return on() && active.copy.isEnabled();
   }

   public static boolean stack() {
      return on() && active.stack.isEnabled();
   }

   public static boolean search() {
      return on() && active.search.isEnabled();
   }
}
