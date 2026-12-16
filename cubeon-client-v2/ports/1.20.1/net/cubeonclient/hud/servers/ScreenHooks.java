package net.cubeonclient.hud.servers;

import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.AllowKeyPress;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AfterMouseClick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AfterMouseRelease;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenHooks {
   private ScreenHooks() {
   }

   public static void afterClick(Screen screen, ScreenHooks.Mouse handler) {
      ScreenMouseEvents.afterMouseClick(screen).register((AfterMouseClick)(s, x, y, button) -> handler.on(s, x, y, button));
   }

   public static void afterRelease(Screen screen, ScreenHooks.Mouse handler) {
      ScreenMouseEvents.afterMouseRelease(screen).register((AfterMouseRelease)(s, x, y, button) -> handler.on(s, x, y, button));
   }

   public static void beforeKey(Screen screen, ScreenHooks.Key handler) {
      ScreenKeyboardEvents.allowKeyPress(screen).register((AllowKeyPress)(s, key, scan, mods) -> !handler.on(s, key, mods));
   }

   public static void beforeDraw(Screen screen, ScreenHooks.Draw handler) {
      ScreenEvents.beforeRender(screen).register(handler::on);
   }

   public static void afterDraw(Screen screen, ScreenHooks.Draw handler) {
      ScreenEvents.afterRender(screen).register(handler::on);
   }

   public static List<AbstractWidget> widgets(Screen screen) {
      return Screens.getButtons(screen);
   }

   public interface Draw {
      void on(Screen var1, GuiGraphics var2, int var3, int var4, float var5);
   }

   public interface Key {
      boolean on(Screen var1, int var2, int var3);
   }

   public interface Mouse {
      void on(Screen var1, double var2, double var4, int var6);
   }
}
