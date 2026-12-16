package net.cubeonclient.hud.chat;

import java.util.List;
import net.cubeonclient.hud.mixin.client.ChatHudAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.ActiveTextCollector.ClickableStyleFinder;
import net.minecraft.client.gui.ActiveTextCollector.Parameters;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

public final class ChatHit {
   private ChatHit() {
   }

   public static Style styleAt(Minecraft client, ChatComponent hud, double mouseX, double mouseY) {
      ClickableStyleFinder finder = new ClickableStyleFinder(client.font, (int)mouseX, (int)mouseY).includeInsertions(true);
      walk(client, hud, finder);
      return finder.result();
   }

   public static int lineAt(Minecraft client, ChatComponent hud, double mouseX, double mouseY) {
      ChatHit.LineFinder finder = new ChatHit.LineFinder(client, (float)mouseX, (float)mouseY);
      walk(client, hud, finder);
      if (finder.hit == null) {
         return -1;
      }

      List<Line> visible = ((ChatHudAccessor)hud).cubeonclient$visibleMessages();

      for (int i = 0; i < visible.size(); i++) {
         if (visible.get(i).content() == finder.hit) {
            return i;
         }
      }

      return -1;
   }

   private static void walk(Minecraft client, ChatComponent hud, ActiveTextCollector collector) {
      boolean restricted = client.player != null && client.player.chatAbilities().hasAnyRestrictions();
      hud.captureClickableText(
         collector,
         client.getWindow().getGuiScaledHeight(),
         client.gui.hud.getGuiTicks(),
         restricted ? DisplayMode.FOREGROUND_RESTRICTED : DisplayMode.FOREGROUND
      );
   }

   private static final class LineFinder implements ActiveTextCollector {
      private final Minecraft client;
      private final float testX;
      private final float testY;
      private final int lineWidth;
      private Parameters parameters = new Parameters(new Matrix3x2f());
      private FormattedCharSequence hit;

      LineFinder(Minecraft client, float testX, float testY) {
         this.client = client;
         this.testX = testX;
         this.testY = testY;
         double scale = (Double)client.options.chatScale().get();
         int chat = ChatComponent.getWidth((Double)client.options.chatWidth().get());
         this.lineWidth = scale > 0.0 ? (int)Math.floor(chat / scale) : chat;
      }

      public Parameters defaultParameters() {
         return this.parameters;
      }

      public void defaultParameters(Parameters parameters) {
         this.parameters = parameters;
      }

      public void accept(TextAlignment alignment, int x, int y, Parameters parameters, FormattedCharSequence text) {
         if (this.hit == null) {
            int left = alignment.calculateLeft(x, this.client.font, text);
            int width = this.client.font.width(text);
            Vector2f a = parameters.pose().transformPosition(new Vector2f(left, y));
            Vector2f b = parameters.pose().transformPosition(new Vector2f(Math.max(left + width, this.lineWidth), y + 9));
            float x0 = Math.min(a.x, b.x);
            float x1 = Math.max(a.x, b.x);
            float y0 = Math.min(a.y, b.y);
            float y1 = Math.max(a.y, b.y);
            if (this.testX >= x0 && this.testX < x1 && this.testY >= y0 && this.testY < y1) {
               this.hit = text;
            }
         }
      }

      public void acceptScrolling(Component text, int left, int right, int top, int bottom, int centre, Parameters parameters) {
      }
   }
}
