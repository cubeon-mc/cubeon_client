package net.cubeonclient.hud.discover;

import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.cubeonclient.client.account.AccountDropdown;
import net.cubeonclient.client.account.AccountSwitcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

final class DiscoverScale {
   static final int MIN_WIDTH = 590;
   static final int MIN_HEIGHT = 300;
   private static DiscoverServersScreen holder;
   private static boolean watching;

   private DiscoverScale() {
   }

   static void hold(DiscoverServersScreen screen) {
      holder = screen;
      AccountDropdown.headerRight = screen::accountRight;
      if (!watching) {
         watching = true;
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> settle());
      }

      apply();
   }

   static boolean holds(Screen screen) {
      return holder == screen;
   }

   static void apply() {
      Minecraft client = Minecraft.getInstance();
      Window window = client.getWindow();
      int wanted = wanted(window.getWidth(), window.getHeight(), client.isEnforceUnicode(), window.calculateScale(0, client.isEnforceUnicode()));
      if (window.getGuiScale() != wanted) {
         window.setGuiScale(wanted);
      }
   }

   static void leaving(Screen screen) {
      if (holder == screen) {
         Minecraft.getInstance().schedule(DiscoverScale::settle);
      }
   }

   private static void settle() {
      if (holder != null) {
         Minecraft client = Minecraft.getInstance();
         Screen now = client.gui.screen();
         if (now != holder && !(now instanceof AccountSwitcher)) {
            holder = null;
            AccountDropdown.headerRight = null;
            Window window = client.getWindow();
            if (window.getGuiScale() != window.calculateScale((Integer)client.options.guiScale().get(), client.isEnforceUnicode())) {
               client.resizeGui();
            }
         }
      }
   }

   static int wanted(int width, int height, boolean unicode, int most) {
      int scale = Math.max(2, (int)Math.floor(height / 540.0F + 0.25F));

      while (scale > 1 && (width / scale < 590 || height / scale < 300)) {
         scale--;
      }

      if (unicode && scale > 2 && scale % 2 != 0) {
         scale--;
      }

      return Math.max(1, Math.min(scale, most));
   }
}
