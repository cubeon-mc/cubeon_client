package net.cubeonclient.hud.chat;

import java.util.List;
import net.cubeonclient.hud.mixin.client.ChatHudAccessor;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;

public final class ChatSlide {
   private static final float GLIDE_NANOS = 2.0E8F;
   private static final int BOTTOM_GAP = 40;
   private static float from;
   private static long since;
   private static int folded;

   private ChatSlide() {
   }

   public static void folded(int lines) {
      folded = lines;
   }

   public static void landed(ChatComponent hud, GuiMessage message) {
      int taken = folded;
      folded = 0;
      if (ChatModule.smooth() && message != null) {
         if (ChatLines.gamesOwn(message.tag())) {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.gui != null && Math.abs(client.gui.hud.getGuiTicks() - message.addedTime()) <= 1) {
               ChatHudAccessor access = (ChatHudAccessor)hud;
               if (access.cubeonclient$scrolledLines() <= 0) {
                  List<Line> visible = access.cubeonclient$visibleMessages();
                  if (!visible.isEmpty() && visible.get(0).endOfEntry()) {
                     int lines = 1;

                     while (lines < visible.size() && !visible.get(lines).endOfEntry()) {
                        lines++;
                     }

                     int moved = lines - taken;
                     if (moved > 0) {
                        long now = System.nanoTime();
                        from = Math.min(left(now) + moved, Math.max(1, hud.getLinesPerPage()));
                        since = now;
                     }
                  }
               }
            }
         }
      }
   }

   private static float left(long now) {
      if (from <= 0.0F) {
         return 0.0F;
      } else {
         float t = (float)(now - since) / 2.0E8F;
         if (!(t >= 1.0F) && !(t < 0.0F)) {
            float k = 1.0F - t;
            return from * k * k * k;
         } else {
            from = 0.0F;
            return 0.0F;
         }
      }
   }

   public static float shift() {
      if (from <= 0.0F) {
         return 0.0F;
      } else {
         float lines = left(System.nanoTime());
         Minecraft client = Minecraft.getInstance();
         if (!(lines <= 0.0F) && client != null && ChatModule.smooth()) {
            double spacing = (Double)client.options.chatLineSpacing().get();
            int lineHeight = (int)(9.0 * (spacing + 1.0));
            double scale = (Double)client.options.chatScale().get();
            double gui = client.getWindow().getGuiScale();
            double screenPixels = Math.round(lines * lineHeight * scale * gui);
            return (float)(screenPixels / gui);
         } else {
            from = 0.0F;
            return 0.0F;
         }
      }
   }

   public static void begin(GuiGraphicsExtractor graphics, float shift) {
      graphics.enableScissor(0, 0, graphics.guiWidth(), graphics.guiHeight() - 40);
      graphics.pose().pushMatrix();
      graphics.pose().translate(0.0F, shift);
   }

   public static void end(GuiGraphicsExtractor graphics) {
      graphics.pose().popMatrix();
      graphics.disableScissor();
   }
}
