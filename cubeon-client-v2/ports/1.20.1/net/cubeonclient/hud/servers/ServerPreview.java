package net.cubeonclient.hud.servers;

import com.mojang.blaze3d.platform.NativeImage;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterTick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.Remove;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.EditServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.cubeonclient.hud.port.ClassicServerState;
import net.cubeonclient.hud.port.ClassicServerState.State;

import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.Util;

public final class ServerPreview {
   private static final int ROW_W = 305;
   private static final int INSET = 2;
   private static final int WRAP = 267;
   private static final long DOUBLE_CLICK_MS = 250L;
   private static long lastRowClick;
   private static final int ICON = 32;
   private static final int GAP = 6;
   private static final int BUTTON_GAP = 6;
   private static final int TIGHTEST_GAP = 2;
   private static final long SETTLE_MS = 500L;
   private static final int WHITE = -1;
   private static final int GREY = -8355712;
   private static final ResourceLocation[] PING = sprites("ping_", 5);
   private static final ResourceLocation[] PINGING = sprites("pinging_", 5);
   private static final ResourceLocation UNREACHABLE = sprite("unreachable");
   private static final ResourceLocation INCOMPATIBLE = sprite("incompatible");
   private static final ResourceLocation JOIN = sprite("join");
   private static final ResourceLocation JOIN_HIGHLIGHTED = sprite("join_highlighted");
   private static final int HOVER = -1601138544;
   private static final Component PINGING_TEXT = Component.translatable("multiplayer.status.pinging").withStyle(ChatFormatting.DARK_GRAY);
   private static final Component DEFAULT_NAME = Component.translatable("selectServer.defaultName");
   private static final ExecutorService PINGERS = pingers();
   private static final ServerStatusPinger pinger = new ServerStatusPinger();
   private static boolean installed;
   private static String address;
   private static volatile ServerData server;
   private static boolean asked;
   private static long settleAt;
   private static FaviconTexture icon;
   private static byte[] shownIcon;

   private static ExecutorService pingers() {
      ThreadPoolExecutor pool = new ThreadPoolExecutor(3, 3, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), task -> {
         Thread thread = new Thread(task, "CubeOnClient server preview");
         thread.setDaemon(true);
         return thread;
      });
      pool.allowCoreThreadTimeOut(true);
      return pool;
   }

   private ServerPreview() {
   }

   public static void install() {
      if (!installed) {
         installed = true;
         ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
            if (screen instanceof EditServerScreen || screen instanceof DirectJoinServerScreen) {
               attach(client, screen, width, height);
            }
         });
      }
   }

   private static void attach(Minecraft client, Screen screen, int width, int height) {
      EditBox name = null;
      EditBox box = null;

      for (GuiEventListener child : screen.children()) {
         if (child instanceof EditBox edit) {
            name = box;
            box = edit;
         }
      }

      if (box != null) {
         EditBox addressBox = box;
         EditBox nameBox = screen instanceof EditServerScreen ? name : null;
         int top = box.getY() + box.getHeight() + 6;
         int gap = 6;

         while (!makeRoom(screen, box, top + 32 + gap, gap, gap == 6 ? height : height - gap)) {
            if (--gap < 2) {
               return;
            }
         }

         int x = width / 2 - 152 + 2;
         ScreenEvents.afterTick(screen).register((AfterTick)s -> tick(client, addressBox.getValue()));
         ScreenHooks.afterDraw(screen, (s, ctx, mouseX, mouseY, delta) -> draw(client, ctx, nameBox, x, top, mouseX, mouseY));
         ScreenHooks.afterClick(screen, (s, mouseX, mouseY, button) -> {
            if (button == 0 && server != null && overRow(mouseX, mouseY, x, top)) {
               long now = Util.getMillis();
               if (!overIcon(mouseX, mouseY, x, top) && now - lastRowClick >= 250L) {
                  lastRowClick = now;
               } else {
                  lastRowClick = 0L;
                  join(nameBox);
               }
            } else {
               lastRowClick = 0L;
            }
         });
         ScreenEvents.remove(screen).register((Remove)s -> forget());
      }
   }

   private static boolean makeRoom(Screen screen, EditBox box, int from, int gap, int height) {
      int boxBottom = box.getY() + box.getHeight();
      List<AbstractWidget> below = new ArrayList<>();

      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget widget && widget != box && widget.getY() >= boxBottom) {
            below.add(widget);
         }
      }

      below.sort(Comparator.comparingInt(AbstractWidget::getY));
      int[] ys = new int[below.size()];
      int next = from;
      int lastOld = Integer.MIN_VALUE;
      int lastNew = 0;
      int rowBottom = from;

      for (int i = 0; i < below.size(); i++) {
         AbstractWidget widget = below.get(i);
         if (widget.getY() != lastOld) {
            lastOld = widget.getY();
            lastNew = next;
         }

         ys[i] = lastNew;
         rowBottom = Math.max(rowBottom, lastNew + widget.getHeight());
         next = rowBottom + gap;
         if (rowBottom > height) {
            return false;
         }
      }

      for (int i = 0; i < below.size(); i++) {
         below.get(i).setY(ys[i]);
      }

      return true;
   }

   private static void tick(Minecraft client, String value) {
      String typed = value.trim();
      if (!typed.equals(address)) {
         boolean first = address == null;
         address = typed;
         pinger.removeAll();
         clearIcon();
         server = null;
         asked = false;
         if (shows(typed)) {
            server = new ServerData(typed, typed, false);
            ClassicServerState.set(server, State.PINGING);
            server.motd = PINGING_TEXT;
            server.status = CommonComponents.EMPTY;
            settleAt = first ? 0L : Util.getMillis() + 500L;
         }
      }

      if (server != null && !asked && Util.getMillis() >= settleAt) {
         asked = true;
         ping(client, server);
      }

      pinger.tick();
   }

   private static boolean shows(String typed) {
      if (!typed.isEmpty() && ServerAddress.isValidAddress(typed)) {
         String host = ServerAddress.parseString(typed).getHost();
         if (host.equalsIgnoreCase("localhost")) {
            return true;
         }

         int dot = host.indexOf(46);
         return dot > 0 && !host.endsWith(".");
      } else {
         return false;
      }
   }

   private static void ping(Minecraft client, ServerData data) {
      PINGERS.submit(
         () -> {
            if (server == data) {
               try {
                  Pings.add(
                     pinger,
                     client,
                     data,
                     () -> {},
                     () -> ClassicServerState.set(data, data.protocol == SharedConstants.getProtocolVersion() ? State.SUCCESSFUL : State.INCOMPATIBLE)
                  );
               } catch (UnknownHostException var3) {
                  ClassicServerState.set(data, State.UNREACHABLE);
                  data.motd = Component.translatable("multiplayer.status.cannot_resolve").withStyle(ChatFormatting.DARK_RED);
               } catch (Exception var4) {
                  ClassicServerState.set(data, State.UNREACHABLE);
                  data.motd = Component.translatable("multiplayer.status.cannot_connect").withStyle(ChatFormatting.DARK_RED);
               }
            }
         }
      );
   }

   private static void forget() {
      pinger.removeAll();
      clearIcon();
      address = null;
      server = null;
      asked = false;
      lastRowClick = 0L;
   }

   private static boolean overIcon(double mouseX, double mouseY, int x, int y) {
      return mouseX >= x && mouseX < x + 32 && mouseY >= y && mouseY < y + 32;
   }

   private static boolean overRow(double mouseX, double mouseY, int x, int y) {
      return mouseX >= x && mouseX < x + Rows.serverContentWidth() && mouseY >= y && mouseY < y + 32;
   }

   private static void join(EditBox nameBox) {
      ServerData data = server;
      if (data != null) {
         String name = nameBox != null && !nameBox.getValue().isEmpty() ? nameBox.getValue() : data.ip;
         joinServer(data.ip, name);
      }
   }

   private static void joinServer(String address, String name) {
      Minecraft client = net.minecraft.client.Minecraft.getInstance();
      if (address != null && !address.isEmpty()) {
         ServerData info = new ServerData(name, address, false);
         Screen back = (Screen)(client.screen == null ? new TitleScreen() : client.screen);
         if (client.level != null) {
            Leave.world(client);
            back = new JoinMultiplayerScreen(new TitleScreen());
         }

         ConnectScreen.startConnecting(back, client, ServerAddress.parseString(address), info, false);
      }
   }

   private static void draw(Minecraft client, GuiGraphics ctx, EditBox nameBox, int x, int y, int mouseX, int mouseY) {
      ServerData data = server;
      if (data != null) {
         Font font = client.font;
         int right = x + Rows.serverContentWidth();
         Component name;
         if (nameBox == null) {
            name = Component.literal(data.ip);
         } else {
            String typedName = nameBox.getValue();
            name = (Component)(typedName.isEmpty() ? DEFAULT_NAME : Component.literal(typedName));
         }

         Component shownCount = ClassicServerState.get(data) == State.INCOMPATIBLE && data.version != null ? data.version : data.status;
         int nameRoom = right - 15 - (shownCount == null ? 0 : font.width(shownCount) + 5) - (x + 32 + 3) - 4;
         if (font.width(name) > nameRoom) {
            String dots = "...";
            name = Component.literal(font.plainSubstrByWidth(name.getString(), Math.max(0, nameRoom - font.width(dots))) + dots);
         }

         ctx.drawString(font, name, x + 32 + 3, y + 1, -1);
         Component motd = data.motd != null ? data.motd : CommonComponents.EMPTY;
         List<FormattedCharSequence> lines = font.split(motd, 267);

         for (int i = 0; i < Math.min(lines.size(), 2); i++) {
            ctx.drawString(font, lines.get(i), x + 32 + 3, y + 12 + 9 * i, -8355712);
         }

         Blit.draw(ctx, favicon(client, data), x, y, 0.0F, 0.0F, 32, 32, 32, 32, 32, 32);
         int barsX = right - 15;
         Blit.sprite(ctx, statusIcon(data), barsX, y, 10, 8);
         Component count = (Component)(ClassicServerState.get(data) == State.INCOMPATIBLE && data.version != null
            ? data.version.copy().withStyle(ChatFormatting.RED)
            : data.status);
         if (count != null) {
            ctx.drawString(font, count, barsX - font.width(count) - 5, y + 1, -8355712);
         }

         if (overRow(mouseX, mouseY, x, y)) {
            ctx.fill(x, y, x + 32, y + 32, -1601138544);
            Blit.sprite(ctx, overIcon(mouseX, mouseY, x, y) ? JOIN_HIGHLIGHTED : JOIN, x, y, 32, 32);
         }
      }
   }

   private static ResourceLocation statusIcon(ServerData data) {
      switch (ClassicServerState.get(data)) {
         case INCOMPATIBLE:
            return INCOMPATIBLE;
         case UNREACHABLE:
            return UNREACHABLE;
         case SUCCESSFUL:
            long ping = data.ping;
            return ping < 150L ? PING[4] : (ping < 300L ? PING[3] : (ping < 600L ? PING[2] : (ping < 1000L ? PING[1] : PING[0])));
         default:
            if (failed(data.motd)) {
               return UNREACHABLE;
            } else {
               int frame = (int)(Util.getMillis() / 100L & 7L);
               return PINGING[frame > 4 ? 8 - frame : frame];
            }
      }
   }

   private static boolean failed(Component motd) {
      return motd != null
         && motd.getContents() instanceof TranslatableContents key
         && (key.getKey().equals("multiplayer.status.cannot_connect") || key.getKey().equals("multiplayer.status.cannot_resolve"));
   }

   private static ResourceLocation favicon(Minecraft client, ServerData data) {
      if (icon == null) {
         icon = FaviconTexture.forServer(client.getTextureManager(), "cubeonclient/preview");
      }

      byte[] bytes = data.getIconBytes();
      if (!Arrays.equals(bytes, shownIcon)) {
         shownIcon = bytes;
         if (bytes == null) {
            icon.clear();
         } else {
            try {
               icon.upload(NativeImage.read(bytes));
            } catch (Throwable var4) {
               icon.clear();
            }
         }
      }

      return icon.textureLocation();
   }

   private static void clearIcon() {
      shownIcon = null;
      if (icon != null) {
         icon.clear();
      }
   }

   private static ResourceLocation sprite(String name) {
      return new ResourceLocation("minecraft", "server_list/" + name);
   }

   private static ResourceLocation[] sprites(String stem, int count) {
      ResourceLocation[] out = new ResourceLocation[count];

      for (int i = 0; i < count; i++) {
         out[i] = sprite(stem + (i + 1));
      }

      return out;
   }
}
