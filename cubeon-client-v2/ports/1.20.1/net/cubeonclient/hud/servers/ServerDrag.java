package net.cubeonclient.hud.servers;

import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.cubeonclient.hud.discover.DiscoverServersScreen;
import net.cubeonclient.hud.mixin.client.ServerSelectionListAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.util.Mth;

public final class ServerDrag {
   private static final double SLACK = 4.0;
   private static final int PITCH_FALLBACK = 36;
   private static final int TRIM = 4;
   private static final float LIFT = 300.0F;
   private static final int EDGE = 26;
   private static final double SCROLL_PER_SECOND = 540.0;
   private static long scrolledAt;
   private static final int ICON_COLUMN = 32;
   private static final double GLIDE_SECONDS = 0.04;
   private static final double SETTLE_NANOS = 1.2E8;
   private static final int OUTLINE = -16777216;
   private static final int RIM = -1;
   private static final int BODY = -267382768;
   private static int carrying = -1;
   private static int slot = -1;
   private static int count;
   private static double grabX;
   private static double grabY;
   private static double pressedAt;
   private static double pressedX;
   private static boolean lifted;
   private static double heldX;
   private static double heldY;
   private static double[] shift;
   private static long shiftedAt;
   private static long settleAt;
   private static double settleFromX;
   private static double settleFromY;
   private static boolean settleMoves;

   private ServerDrag() {
   }

   public static void install() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         if (screen instanceof JoinMultiplayerScreen && !(screen instanceof DiscoverServersScreen)) {
            finish(screen);
            ScreenHooks.afterClick(screen, ServerDrag::grab);
            ScreenHooks.afterRelease(screen, ServerDrag::release);
            ScreenHooks.beforeDraw(screen, ServerDrag::aim);
            ScreenHooks.afterDraw(screen, ServerDrag::carry);
            ScreenEvents.remove(screen).register(ServerDrag::finish);
         }
      });
   }

   public static boolean carrying() {
      return lifted;
   }

   public static boolean inHand(int index) {
      return lifted && index == carrying;
   }

   public static float shiftFor(int index) {
      double[] now = shift;
      return lifted && now != null && index >= 0 && index < now.length && index != carrying ? (float)now[index] : 0.0F;
   }

   public static int slotFor(int index) {
      if (!lifted || index >= count) {
         return index;
      }

      if (index == carrying) {
         return -1;
      }

      int without = index < carrying ? index : index - 1;
      return without < slot ? without : without + 1;
   }

   private static void grab(Screen screen, double mouseX, double mouseY, int button) {
      finish(screen);
      if (button == 0 && screen instanceof JoinMultiplayerScreen multiplayer) {
         ServerSelectionList list = listIn(screen);
         if (list != null) {
            int left = list.getRowLeft();
            if (!(mouseX < left) && !(mouseX > left + list.getRowWidth())) {
               if (!(mouseX < left + 2 + 32)) {
                  if (list.isMouseOver(mouseX, mouseY)) {
                     int saved = multiplayer.getServers().size();
                     int row = rowUnder(list, mouseY);
                     if (row >= 0 && row < saved) {
                        carrying = row;
                        slot = row;
                        count = saved;
                        grabX = mouseX - left;
                        grabY = mouseY - Rows.top(list, row);
                        pressedAt = mouseY;
                        pressedX = mouseX;
                     }
                  }
               }
            }
         }
      }
   }

   private static double pointerX(int fallback) {
      Minecraft client = net.minecraft.client.Minecraft.getInstance();
      return client == null ? fallback : client.mouseHandler.xpos()*client.getWindow().getGuiScaledWidth()/client.getWindow().getScreenWidth();
   }

   private static double pointerY(int fallback) {
      Minecraft client = net.minecraft.client.Minecraft.getInstance();
      return client == null ? fallback : client.mouseHandler.ypos()*client.getWindow().getGuiScaledHeight()/client.getWindow().getScreenHeight();
   }

   private static void aim(Screen screen, GuiGraphics ctx, int mouseX, int mouseY, float tickDelta) {
      if (carrying >= 0) {
         ServerSelectionList list = listIn(screen);
         if (list == null) {
            drop();
         } else if (settleAt != 0L) {
            glide(list);
         } else if (count > 1) {
            double pointerX = pointerX(mouseX);
            double pointerY = pointerY(mouseY);
            if (!lifted) {
               if (Math.hypot(pointerX - pressedX, pointerY - pressedAt) < 4.0) {
                  return;
               }

               lifted = true;
            }

            scrollAtEnds(list, pointerY);
            heldX = pointerX - grabX;
            heldY = pointerY - grabY;
            int pitch = pitch(list);
            double middle = heldY + (pitch - 4) / 2.0;
            slot = Mth.clamp(Mth.floor((middle - Rows.top(list, 0)) / pitch), 0, count - 1);
            glide(list);
         }
      }
   }

   private static void glide(ServerSelectionList list) {
      long now = System.nanoTime();
      double seconds = shiftedAt == 0L ? 0.0 : Math.min(0.1, (now - shiftedAt) / 1.0E9);
      shiftedAt = now;
      if (count > 0) {
         if (shift == null || shift.length != count) {
            shift = new double[count];
         }

         double part = 1.0 - Math.exp(-seconds / 0.04);
         int pitch = pitch(list);

         for (int index = 0; index < count; index++) {
            if (index != carrying) {
               double target = (double)(slotFor(index) - index) * pitch;
               double next = shift[index] + (target - shift[index]) * part;
               shift[index] = Math.abs(target - next) < 0.05 ? target : next;
            }
         }
      }
   }

   private static void carry(Screen screen, GuiGraphics ctx, int mouseX, int mouseY, float tickDelta) {
      if (lifted) {
         ServerSelectionList list = listIn(screen);
         if (list != null) {
            List<Entry> rows = list.children();
            if (carrying >= 0 && carrying < rows.size()) {
               double atX = heldX;
               double atY = heldY;
               boolean landed = false;
               if (settleAt != 0L) {
                  double t = Math.min(1.0, (System.nanoTime() - settleAt) / 1.2E8);
                  double eased = 1.0 - (1.0 - t) * (1.0 - t) * (1.0 - t);
                  int to = Mth.clamp(slot, 0, rows.size() - 1);
                  atX = settleFromX + (list.getRowLeft() - settleFromX) * eased;
                  atY = settleFromY + (Rows.top(list, to) - settleFromY) * eased;
                  landed = t >= 1.0;
               }

               int width = Rows.contentWidth(list);
               int height = Math.max(1, pitch(list) - 4);
               int x = Mth.floor(atX);
               int y = Mth.floor(atY);
               Gui.push(ctx);
               Gui.move(ctx, (float)(atX - x), (float)(atY - y));
               Gui.lift(ctx, 300.0F);
               ctx.fill(x - 2, y - 2, x + width + 2, y + height + 2, -16777216);
               ctx.fill(x - 1, y - 1, x + width + 1, y + height + 1, -1);
               ctx.fill(x, y, x + width, y + height, -267382768);
               Rows.render(
                  (net.minecraft.client.gui.components.ObjectSelectionList.Entry<?>)rows.get(carrying),
                  ctx,
                  carrying,
                  x,
                  y,
                  width,
                  height,
                  -1,
                  -1,
                  false,
                  tickDelta
               );
               Gui.pop(ctx);
               if (landed) {
                  finish(screen);
               }
            } else {
               drop();
            }
         }
      }
   }

   private static void release(Screen screen, double mouseX, double mouseY, int button) {
      if (!lifted) {
         drop();
      } else if (settleAt == 0L) {
         settleMoves = slot >= 0 && slot != carrying && screen instanceof JoinMultiplayerScreen && overList(screen, mouseX, mouseY);
         if (!settleMoves) {
            slot = carrying;
         }

         settleFromX = heldX;
         settleFromY = heldY;
         settleAt = System.nanoTime();
      }
   }

   private static void finish(Screen screen) {
      boolean move = settleAt != 0L && settleMoves && carrying >= 0 && slot >= 0 && slot != carrying;
      int from = carrying;
      int to = slot;
      drop();
      if (move && screen instanceof JoinMultiplayerScreen multiplayer) {
         ServerList servers = multiplayer.getServers();
         if (servers != null && from < servers.size() && to < servers.size()) {
            ServerSelectionList list = listIn(screen);
            boolean rowsToo = list != null && list.children().size() >= servers.size();
            List<?> kept = rowsToo ? ((ServerSelectionListAccessor)list).cubeonclient$onlineServers() : null;
            boolean keptToo = kept != null && kept.size() == servers.size();
            int step = to > from ? 1 : -1;
            ServerData moved = servers.get(from);

            for (int at = from; at != to; at += step) {
               servers.replace(at, servers.get(at + step));
               if (rowsToo) {
                  ((RowTops)list).cubeonclient$swapRows(at, at + step);
               }

               if (keptToo) {
                  Collections.swap(kept, at, at + step);
               }
            }

            servers.replace(to, moved);
            servers.save();
            if (rowsToo) {
               list.setSelected((Entry)list.children().get(to));
            } else if (list != null) {
               list.updateOnlineServers(servers);
            }
         }
      }
   }

   private static boolean overList(Screen screen, double mouseX, double mouseY) {
      ServerSelectionList list = listIn(screen);
      return list != null && list.isMouseOver(mouseX, mouseY);
   }

   private static void drop() {
      carrying = -1;
      slot = -1;
      count = 0;
      lifted = false;
      scrolledAt = 0L;
      shift = null;
      shiftedAt = 0L;
      settleAt = 0L;
      settleMoves = false;
   }

   private static void scrollAtEnds(ServerSelectionList list, double mouseY) {
      long now = System.nanoTime();
      long then = scrolledAt;
      scrolledAt = 0L;
      int furthest = Rows.maxScroll(list);
      if (furthest > 0) {
         double above = ((net.cubeonclient.hud.port.ClassicListBounds)list).cubeon$top() + 26 - mouseY;
         double below = mouseY - (((net.cubeonclient.hud.port.ClassicListBounds)list).cubeon$bottom() - 26);
         if (!(above <= 0.0) || !(below <= 0.0)) {
            scrolledAt = now;
            if (then != 0L) {
               double seconds = Math.min(0.1, (now - then) / 1.0E9);
               double by = above > 0.0 ? -540.0 * seconds * Math.min(above, 26.0) / 26.0 : 540.0 * seconds * Math.min(below, 26.0) / 26.0;
               if (by != 0.0) {
                  Rows.setScroll(list, Mth.clamp(Rows.scroll(list) + by, 0.0, furthest));
               }
            }
         }
      }
   }

   private static ServerSelectionList listIn(Screen screen) {
      if (screen == null) {
         return null;
      }

      for (GuiEventListener element : screen.children()) {
         if (element instanceof ServerSelectionList list) {
            return list;
         }
      }

      return null;
   }

   private static int pitch(ServerSelectionList list) {
      List<?> rows = list.children();
      return rows.size() > 1 ? Rows.top(list, 1) - Rows.top(list, 0) : 36;
   }

   private static int rowUnder(ServerSelectionList list, double mouseY) {
      List<?> rows = list.children();
      int pitch = pitch(list);

      for (int i = 0; i < rows.size(); i++) {
         int top = Rows.top(list, i);
         if (mouseY >= top && mouseY < top + pitch) {
            return i;
         }
      }

      return -1;
   }
}
