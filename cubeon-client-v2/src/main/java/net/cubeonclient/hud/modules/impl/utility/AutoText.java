package net.cubeonclient.hud.modules.impl.utility;

import java.util.Arrays;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.TextSetting;
import net.minecraft.util.StringUtil;

public class AutoText extends Module {
   private final TextSetting text1 = this.register(new TextSetting("message_1", "First quick message", "GG!"));
   private final TextSetting text2 = this.register(new TextSetting("message_2", "Second quick message", "Good luck!"));
   private final TextSetting text3 = this.register(new TextSetting("message_3", "Third quick message", "Nice shot!"));
   private final KeybindSetting key1 = this.register(new KeybindSetting("key_1", "Key for message 1", 89));
   private final KeybindSetting key2 = this.register(new KeybindSetting("key_2", "Key for message 2", 90));
   private final KeybindSetting key3 = this.register(new KeybindSetting("key_3", "Key for message 3", 91));
   private boolean[] keyWasPressed = new boolean[3];
   private static final long COOLDOWN_NANOS = 1000000000L;
   private final long[] lastSentNanos = new long[3];

   public AutoText() {
      super("AutoText", "Send predefined messages quickly with keybinds (Numpad 1-3 by default)", Category.UTILITY);
      Arrays.fill(this.lastSentNanos, System.nanoTime() - 1000000000L);
   }

   private boolean cooledDown(int index) {
      long now = System.nanoTime();
      if (now - this.lastSentNanos[index] < 1000000000L) {
         return false;
      }

      this.lastSentNanos[index] = now;
      return true;
   }

   @Override
   protected void onEnable() {
      this.keyWasPressed = new boolean[3];
   }

   @Override
   public void onInputSuppressed() {
      Arrays.fill(this.keyWasPressed, false);
   }

   @Override
   public void onTick() {
      if (this.isInGame() && mc.gui.screen() == null) {
         if (this.key1.getValue() != 0) {
            boolean pressed = GameplayInput.isKeyDown(this.key1.getValue());
            if (pressed && !this.keyWasPressed[0] && this.cooledDown(0)) {
               this.sendText(this.text1.getValue());
            }

            this.keyWasPressed[0] = pressed;
         }

         if (this.key2.getValue() != 0) {
            boolean pressed = GameplayInput.isKeyDown(this.key2.getValue());
            if (pressed && !this.keyWasPressed[1] && this.cooledDown(1)) {
               this.sendText(this.text2.getValue());
            }

            this.keyWasPressed[1] = pressed;
         }

         if (this.key3.getValue() != 0) {
            boolean pressed = GameplayInput.isKeyDown(this.key3.getValue());
            if (pressed && !this.keyWasPressed[2] && this.cooledDown(2)) {
               this.sendText(this.text3.getValue());
            }

            this.keyWasPressed[2] = pressed;
         }
      }
   }

   private void sendText(String text) {
      if (text != null) {
         text = StringUtil.filterText(text);
         if (!text.isBlank()) {
            if (mc.getConnection() != null) {
               if (text.startsWith("/")) {
                  mc.getConnection().sendCommand(text.substring(1));
               } else {
                  mc.getConnection().sendChat(StringUtil.trimChatMessage(text));
               }
            }
         }
      }
   }
}
