package net.cubeonclient.hud.servers;

import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.AllowKeyPress;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AfterMouseClick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AfterMouseRelease;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenHooks {
   private ScreenHooks() {
   }

   public static void afterClick(Screen screen, ScreenHooks.Mouse handler) {
      ScreenMouseEvents.afterMouseClick(screen).register((AfterMouseClick)(s, click, doubled) -> {
         handler.on(s, click.x(), click.y(), click.button());
         return false;
      });
   }

   public static void afterRelease(Screen screen, ScreenHooks.Mouse handler) {
      ScreenMouseEvents.afterMouseRelease(screen).register((AfterMouseRelease)(s, click, doubled) -> {
         handler.on(s, click.x(), click.y(), click.button());
         return false;
      });
   }

   public static void beforeKey(Screen screen, ScreenHooks.Key handler) {
      ScreenKeyboardEvents.allowKeyPress(screen).register((AllowKeyPress)(s, event) -> !handler.on(s, event.key(), event.modifiers()));
   }

   public static void beforeDraw(Screen screen, ScreenHooks.Draw handler) {
      ScreenEvents.beforeExtract(screen).register(handler::on);
   }

   public static void afterDraw(Screen screen, ScreenHooks.Draw handler) {
      ScreenEvents.afterExtract(screen).register(handler::on);
   }

   public static List<AbstractWidget> widgets(Screen screen) {
      return Screens.getWidgets(screen);
   }

   public interface Draw {
      void on(Screen var1, GuiGraphicsExtractor var2, int var3, int var4, float var5);
   }

   public interface Key {
      boolean on(Screen var1, int var2, int var3);
   }

   public interface Mouse {
      void on(Screen var1, double var2, double var4, int var6);
   }
}
