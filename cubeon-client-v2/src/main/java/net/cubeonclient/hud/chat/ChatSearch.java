package net.cubeonclient.hud.chat;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.Remove;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import net.cubeonclient.hud.servers.ScreenHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class ChatSearch {
   private static final int ABOVE_BOTTOM = 38;
   private static final int STRIP_H = 12;
   private static final int MAX = 64;
   private static String query = "";
   private static String queryLower = "";
   private static final long PAUSE_NS = 120000000L;
   private static boolean pending;
   private static long typedAt;
   private static final Map<GuiMessage, String> LOWER = new IdentityHashMap<>();
   private static EditBox box;
   private static EditBox input;

   private ChatSearch() {
   }

   public static void install() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         if (screen instanceof ChatScreen) {
            place(client, screen);
         }
      });
   }

   public static boolean active() {
      return !query.isEmpty() && ChatModule.search();
   }

   public static boolean hidden(GuiMessage message) {
      if (active() && message != null && message.content() != null) {
         String lower = LOWER.get(message);
         if (lower == null) {
            String plain = ChatFormatting.stripFormatting(ChatLines.plain(message.content()));
            if (plain == null) {
               return false;
            }

            lower = plain.toLowerCase(Locale.ROOT);
            if (LOWER.size() >= 4096) {
               LOWER.clear();
            }

            LOWER.put(message, lower);
         }

         return !lower.contains(queryLower);
      } else {
         return false;
      }
   }

   private static void place(Minecraft client, Screen screen) {
      if (ChatModule.search()) {
         EditBox own = null;

         for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox field) {
               own = field;
               break;
            }
         }

         if (own != null) {
            input = own;
            int top = screen.height - 38;
            int right = right(client);
            EditBox field = new EditBox(client.font, 4, top + 2, right - 4, 12, Component.literal("Search")) {
               public ComponentPath nextFocusPath(FocusNavigationEvent event) {
                  return null;
               }
            };
            field.setBordered(false);
            field.setMaxLength(64);
            field.setHint(Component.literal("Search"));
            field.setValue(query);
            field.setResponder(text -> {
               if (!text.equals(query)) {
                  query = text;
                  queryLower = text.toLowerCase(Locale.ROOT);
                  if (text.isEmpty()) {
                     pending = false;
                     refresh(client);
                  } else {
                     pending = true;
                     typedAt = System.nanoTime();
                  }
               }
            });
            ScreenHooks.widgets(screen).add(field);
            box = field;
            ScreenHooks.beforeDraw(screen, (s, graphics, mouseX, mouseY, delta) -> {
               if (pending && System.nanoTime() - typedAt >= 120000000L) {
                  pending = false;
                  refresh(client);
               }

               if (client.options != null) {
                  graphics.fill(0, top, right, top + 12, client.options.getBackgroundColor(Integer.MIN_VALUE));
               }
            });
            ScreenHooks.afterClick(screen, (s, x, y, button) -> {
               if (box != null && input != null) {
                  if (over(box, x, y)) {
                     focusSearch(s);
                  } else if (over(input, x, y)) {
                     focusInput(s);
                  }
               }
            });
            ScreenHooks.beforeKey(screen, (s, key, mods) -> {
               if (box != null && input != null) {
                  boolean searching = s.getFocused() == box;
                  if (key == 43) {
                     if (searching) {
                        focusInput(s);
                        return true;
                     } else if (input.getValue().isEmpty()) {
                        focusSearch(s);
                        return true;
                     } else {
                        return false;
                     }
                  } else {
                     if (!searching) {
                        return false;
                     }

                     if (key != 40 && key != 88) {
                        return key == 82 || key == 81;
                     }

                     focusInput(s);
                     return true;
                  }
               } else {
                  return false;
               }
            });
            ScreenEvents.remove(screen).register((Remove)closed -> closed(client));
         }
      }
   }

   private static int right(Minecraft client) {
      if (client.options == null) {
         return 60;
      }

      float scale = ((Double)client.options.chatScale().get()).floatValue();
      if (scale <= 0.0F) {
         return 60;
      }

      int wrap = Mth.ceil(ChatComponent.getWidth((Double)client.options.chatWidth().get()) / scale);
      return Math.max(60, Math.round((wrap + 12) * scale));
   }

   private static void focusSearch(Screen screen) {
      input.setCanLoseFocus(true);
      input.setFocused(false);
      screen.setFocused(box);
   }

   private static void focusInput(Screen screen) {
      screen.setFocused(input);
      input.setCanLoseFocus(false);
   }

   private static boolean over(AbstractWidget widget, double x, double y) {
      return x >= widget.getX() && x < widget.getX() + widget.getWidth() && y >= widget.getY() && y < widget.getY() + widget.getHeight();
   }

   private static void refresh(Minecraft client) {
      if (client != null && client.gui != null) {
         client.gui.hud.getChat().rescaleChat();
      }
   }

   private static void closed(Minecraft client) {
      pending = false;
      LOWER.clear();
      box = null;
      input = null;
      if (!query.isEmpty()) {
         query = "";
         queryLower = "";
         refresh(client);
      }
   }
}
