package net.cubeonclient.hud.discover;

import com.cubeon.client.ui.ClientUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.cubeonclient.core.discover.DiscoverFeed;
import net.cubeonclient.hud.gui.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.cubeonclient.hud.port.KeyEvent;
import net.cubeonclient.hud.port.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.cubeonclient.hud.port.ClassicServerState;
import net.cubeonclient.hud.port.ClassicServerState.State;
import net.minecraft.client.server.LanServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoverList extends ServerSelectionList {
   static final int CARD_H = 65;
   static final int GAP = 6;
   static final int ENTRY_H = 71;
   static final int MAX_WIDTH = 660;
   static final int SIDE = 10;
   static final int MIN_WIDTH = 540;
   private static final int RANK_W = 40;
   private static final int MOTD_TEXT_W = 271;
   private static final int MOTD_W = 279;
   private static final int MOTD_H = 28;
   private static final int EDGE = 9;
   private static final int ICON = 16;
   private static final int LINE = 11;
   private static final int FIELD_H = 17;
   private static final int FIELD_GAP = 4;
   private static final int BUTTON_H = 22;
   private static final long COPIED_MS = 1000L;
   private static final long DOUBLE_CLICK_MS = 400L;
   private static final int CARD = -15461353;
   private static final int CARD_HOT = -15132388;
   private static final int CARD_LIGHT = -14408665;
   private static final int CARD_DARK = -16250870;
   private static final int RANK_CELL = -14935008;
   private static final int MOTD_BOX = -16053491;
   private static final int MOTD_TEXT = -8355712;
   private static final int WHITE = -1;
   private static final int GREY = -5592406;
   private static final int ADDRESS = -2039584;
   private static final int FEATURED_COLOR = ClientUi.ACCENT_HI;
   private static final int RED = -43691;
   private static final int GREEN = -11141291;
   private static final int[] RANK_COLORS = new int[]{ClientUi.ACCENT_HI, -2565928, ClientUi.DIM};
   private static final ResourceLocation UNREACHABLE = new ResourceLocation("server_list/unreachable");
   private static final ResourceLocation INCOMPATIBLE = new ResourceLocation("server_list/incompatible");
   private static final ResourceLocation[] PING = sprites("server_list/ping_");
   private static final ResourceLocation[] PINGING = sprites("server_list/pinging_");
   private static final ResourceLocation NO_ICON = new ResourceLocation("textures/misc/unknown_server.png");
   private static final Component JOIN = Component.literal("Join");
   private static final String COPIED = "Copied";
   private static final String FEATURED = "Featured";
   private static final String ONLINE = "Online";
   private static final String OFFLINE = "Offline";
   private static final String ASKING = "Pinging...";
   private static final String CUT = "...";
   private static final String[] TROPHY = new String[]{
      "..aaaaaaaa..",
      "aaahaaaaaaaa",
      "a.ahaaaaas.a",
      "a.ahaaaaas.a",
      ".aahaaaaasa.",
      "..ahaaaasa..",
      "...aaaaaa...",
      "....aaaa....",
      ".....as.....",
      ".....as.....",
      "...aaaaaa...",
      "..dddddddd.."
   };
   private static final float OUT_OF_SIGHT = 100000.0F;
   private static final int NOWHERE = -1073741824;
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Discover");
   private final DiscoverServersScreen screen;
   private DiscoverList.Row lastClicked;
   private long lastClickedAt;

   DiscoverList(DiscoverServersScreen screen, Minecraft client, int width, int height, int top) {
      super(screen, client, width, height, top, top+height, 71);
      this.screen = screen;
   }

   private static ResourceLocation[] sprites(String stem) {
      ResourceLocation[] all = new ResourceLocation[5];

      for (int i = 0; i < all.length; i++) {
         all[i] = new ResourceLocation(stem + (i + 1));
      }

      return all;
   }

   public void updateOnlineServers(ServerList servers) {
      DiscoverServerList discovered = servers instanceof DiscoverServerList list ? list : null;
      List<Entry> rows = new ArrayList<>(servers.size());

      for (int i = 0; i < servers.size(); i++) {
         ServerData server = servers.get(i);
         rows.add(new DiscoverList.Row(this.screen, server, discovered == null ? null : discovered.listed(server)));
      }

      this.lastClicked = null;
      this.replaceEntries(rows);
   }

   public void updateNetworkServers(List<LanServer> servers) {
   }

   protected void swap(int first, int second) {
   }

   public int getRowWidth() {
      return Math.max(540, Math.min(660, this.getWidth() - 20));
   }

   protected int scrollBarX() {
      return this.getRowRight() + 2;
   }

   protected void extractListBackground(GuiGraphics graphics) {
   }

   protected void extractListSeparators(GuiGraphics graphics) {
   }

   boolean clicked(double x, double y) {
      if (!(x < this.getX()) && !(x >= this.getRight()) && !(y < this.getY()) && !(y >= this.getBottom()) && !(x >= this.scrollBarX())) {
         for (Entry entry : this.children()) {
            if (entry instanceof DiscoverList.Row row) {
               DiscoverList.Parts p = row.parts();
               if (inside(x, y, p.x(), p.y(), p.width(), 65)) {
                  row.click(x, y, p);
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   void askAgain() {
      for (Entry entry : this.children()) {
         if (entry instanceof DiscoverList.Row row) {
            ServerData server = row.getServerData();
            if (ClassicServerState.get(server) != State.SUCCESSFUL && ClassicServerState.get(server) != State.INCOMPATIBLE) {
               ClassicServerState.set(server, State.INITIAL);
            }
         }
      }
   }

   private static float large() {
      int scale = (int)net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
      return (float)Math.max(scale + 1, Math.round(1.375F * scale)) / scale;
   }

   private static void sized(GuiGraphics graphics, Font font, String text, float x, float y, float size, int color) {
      float unit = (float)net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
      graphics.pose().pushPose();
      graphics.pose().translate(Math.round(x * unit) / unit, Math.round(y * unit) / unit, 0);
      graphics.pose().scale(size, size, 1);
      graphics.drawString(font, text, 0, 0, color);
      graphics.pose().popPose();
   }

   private static boolean inside(double pointX, double pointY, int x, int y, int width, int height) {
      return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
   }

   private static String players(int online) {
      return String.format(Locale.ROOT, "%,d online", online);
   }

   private static int bars(long ping) {
      return ping < 150L ? 5 : (ping < 300L ? 4 : (ping < 600L ? 3 : (ping < 1000L ? 2 : 1)));
   }

   private static void trophy(GuiGraphics graphics, int x, int y) {
      for (int row = 0; row < TROPHY.length; row++) {
         String line = TROPHY[row];
         int from = 0;

         while (from < line.length()) {
            char kind = line.charAt(from);
            int until = from + 1;

            while (until < line.length() && line.charAt(until) == kind) {
               until++;
            }
            int color = switch (kind) {
               case 'a' -> ClientUi.ACCENT;
               case 'd' -> 0xFF275623;
               case 'h' -> ClientUi.ACCENT_HI;
               case 's' -> 0xFF3A742F;
               default -> 0;
            };
            if (color != 0) {
               graphics.fill(x + from, y + row, x + until, y + row + 1, color);
            }

            from = until;
         }
      }
   }

   private record Parts(int x, int y, int width, int motdX, int nameX, int nameWidth, int addressX, int addressWidth, int fieldY, int buttonY) {
   }

   public int getX(){return x0;}public int getY(){return y0;}public int getRight(){return x1;}public int getBottom(){return y1;}public int getWidth(){return width;}public int getHeight(){return height;}
   public void updateSizeAndPosition(int w,int h,int x,int y){updateSize(w,h,y,y+h);setLeftPos(x);}
   
   private final class Row extends OnlineServerEntry {
      private final DiscoverFeed.Server listed;
      private ResourceLocation icon;
      private long copiedAt;
      int rowX,rowY,rowWidth;
      int getX(){return rowX;}int getY(){return rowY;}int getWidth(){return rowWidth;}
      void join(){DiscoverList.this.screen.join(this.getServerData());}


      Row(DiscoverServersScreen screen, ServerData server, DiscoverFeed.Server listed) {
         super(screen, server);
         this.listed = listed;
      }

      private DiscoverList.Parts parts() {
         int x = this.getX();
         int y = this.getY() + 3;
         int width = this.getWidth();
         int gap = width >= 620 ? 13 : 8;
         int rest = width - 2 - 40 - 279 - 3 * gap - 9;
         int addressWidth = Math.max(100, Math.min(125, rest - 150));
         int addressX = x + width - 1 - 9 - addressWidth;
         int motdX = x + 1 + 40 + gap;
         int nameX = motdX + 279 + gap;
         int fieldY = y + 11;
         return new DiscoverList.Parts(x, y, width, motdX, nameX, addressX - gap - nameX, addressX, addressWidth, fieldY, fieldY + 17 + 4);
      }

      protected void drawIcon(GuiGraphics graphics, int x, int y, ResourceLocation texture) {
         this.icon = texture;
      }

      public void render(GuiGraphics graphics,int index,int y,int x,int width,int height,int mouseX,int mouseY,boolean hovered,float delta) {
         this.rowX=x;this.rowY=y;this.rowWidth=width;
         graphics.pose().pushPose();
         graphics.pose().translate(-100000.0F, 0.0F, 0);
         super.render(graphics,index,y,x,width,height,-1073741824,-1073741824,false,delta);
         graphics.pose().popPose();
         Font font = net.minecraft.client.Minecraft.getInstance().font;
         ServerData server = this.getServerData();
         DiscoverList.Parts p = this.parts();
         boolean over = hovered && DiscoverList.inside(mouseX, mouseY, p.x(), p.y(), p.width(), 65);
         Fx.box(graphics, p.x(), p.y(), p.width(), CARD_H, 7, over ? -15132388 : -15461353, -14408665);
         Fx.round(graphics, p.x() + 3, p.y() + 3, 36, CARD_H - 6, 5, -14935008);
         float large = DiscoverList.large();
         this.rank(graphics, font, p.x() + 1 + 20.0F, p.y() + 32.5F, large);
         this.motd(graphics, font, server, p.motdX(), p.y() + 18);
         this.name(graphics, font, server, p, large);
         boolean onField = over && DiscoverList.inside(mouseX, mouseY, p.addressX() + 1, p.fieldY(), p.addressWidth() - 2, 17);
         boolean onButton = over && DiscoverList.inside(mouseX, mouseY, p.addressX(), p.buttonY(), p.addressWidth(), 22);
         this.address(graphics, font, server, p, onField);
         Fx.plate(graphics, p.addressX(), p.buttonY(), p.addressWidth(), 22, 5, onButton ? 1.0F : 0.0F);
         graphics.drawCenteredString(font, DiscoverList.JOIN, p.addressX() + p.addressWidth() / 2, p.buttonY() + 7, -1);
         if (onField || onButton) {

         }
      }

      private void rank(GuiGraphics graphics, Font font, float middleX, float middleY, float large) {
         if (this.listed != null) {
            if (this.listed.featured()) {
               DiscoverList.trophy(graphics, Math.round(middleX) - DiscoverList.TROPHY.length / 2, Math.round(middleY) - DiscoverList.TROPHY.length / 2);
            } else {
               int rank = this.listed.rank();
               if (rank > 0) {
                  String text = "#" + rank;
                  DiscoverList.sized(
                     graphics,
                     font,
                     text,
                     middleX - (font.width(text) - 1) * large / 2.0F,
                     middleY - 3.5F * large,
                     large,
                     rank <= DiscoverList.RANK_COLORS.length ? DiscoverList.RANK_COLORS[rank - 1] : -5592406
                  );
               }
            }
         }
      }

      private void motd(GuiGraphics graphics, Font font, ServerData server, int x, int y) {
         Fx.round(graphics, x, y, 279, 28, 5, -16053491);
         Component motd = server.motd == null ? CommonComponents.EMPTY : server.motd;
         List<FormattedCharSequence> lines = font.split(motd, 271);
         int shown = Math.min(lines.size(), 2);
         int textY = y + (28 - (shown * 9 - 1)) / 2;

         for (int i = 0; i < shown; i++) {
            graphics.drawString(font, lines.get(i), x + 4, textY + i * 9, -8355712);
         }
      }

      private void name(GuiGraphics graphics, Font font, ServerData server, DiscoverList.Parts p, float large) {
         boolean featured = this.listed != null && this.listed.featured();
         int lines = featured ? 2 : 1;
         int height = 19 + lines * 11 - 2;
         int top = p.y() + (65 - height) / 2;
         net.cubeonclient.hud.port.ClassicDraw.blit(graphics, this.icon == null ? DiscoverList.NO_ICON : this.icon, p.nameX(), top, 0.0F, 0.0F, 16, 16, 16, 16);
         int textX = p.nameX() + 16 + 5;
         int room = p.nameX() + p.nameWidth() - textX;
         String name = server.name == null ? "" : server.name;
         float size = font.width(name) * large <= room ? large : 1.0F;
         if (font.width(name) * size > room) {
            name = font.plainSubstrByWidth(name, Math.max(0, room - font.width("..."))) + "...";
         }

         DiscoverList.sized(graphics, font, name, textX, top + 8.0F - 3.5F * size, size, -1);
         int y = top + 16 + 3;
         if (featured) {
            graphics.drawString(font, FEATURED, p.nameX(), y, FEATURED_COLOR);
            y += 11;
         }

         this.status(graphics, font, server, p.nameX(), y, p.nameWidth());
      }

      private void status(GuiGraphics graphics, Font font, ServerData server, int x, int y, int width) {
         int color = -5592406;
         ResourceLocation bars;
         String text;
         switch (ClassicServerState.get(server)) {
            case SUCCESSFUL:
               bars = DiscoverList.PING[DiscoverList.bars(server.ping) - 1];
               text = server.players == null ? "Online" : DiscoverList.players(server.players.online());
               break;
            case INCOMPATIBLE:
               bars = DiscoverList.INCOMPATIBLE;
               text = server.version == null ? "" : server.version.getString();
               color = -43691;
               break;
            case UNREACHABLE:
               bars = DiscoverList.UNREACHABLE;
               text = "Offline";
               color = -43691;
               break;
            default:
               int step = (int)(Util.getMillis() / 100L + DiscoverList.this.children().indexOf(this) * 2L & 7L);
               bars = DiscoverList.PINGING[step > 4 ? 8 - step : step];
               text = this.listed != null && this.listed.players() >= 0 ? DiscoverList.players(this.listed.players()) : "Pinging...";
         }

         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, bars, x, y, 10, 8);
         int room = width - 14;
         if (font.width(text) > room) {
            text = font.plainSubstrByWidth(text, Math.max(0, room - font.width("..."))) + "...";
         }

         graphics.drawString(font, text, x + 14, y, color);
      }

      private void address(GuiGraphics graphics, Font font, ServerData server, DiscoverList.Parts p, boolean hot) {
         int x = p.addressX() + 1;
         int width = p.addressWidth() - 2;
         Fx.plate(graphics, x, p.fieldY(), width, 17, 4, hot ? 1.0F : 0.0F);
         boolean copied = this.copiedAt != 0L && Util.getMillis() - this.copiedAt < 1000L;
         String text = copied ? "Copied" : (server.ip == null ? "" : server.ip);
         int room = width - 8;
         if (font.width(text) > room) {
            text = font.plainSubstrByWidth(text, Math.max(0, room - font.width("..."))) + "...";
         }

         graphics.drawString(font, text, x + (width - font.width(text)) / 2, p.fieldY() + 5, copied ? -11141291 : -2039584);
      }

      void click(double x, double y, DiscoverList.Parts p) {
         String address = this.getServerData().ip;
         if (DiscoverList.inside(x, y, p.addressX(), p.buttonY(), p.addressWidth(), 22)) {
            DiscoverList.LOGGER.debug("Join pressed on the card of {}", address);
            net.cubeonclient.hud.port.ClassicSound.click(net.minecraft.client.Minecraft.getInstance().getSoundManager());
            this.join();
         } else if (DiscoverList.inside(x, y, p.addressX() + 1, p.fieldY(), p.addressWidth() - 2, 17)) {
            DiscoverList.LOGGER.debug("Address copied: {}", address);
            net.cubeonclient.hud.port.ClassicSound.click(net.minecraft.client.Minecraft.getInstance().getSoundManager());
            net.minecraft.client.Minecraft.getInstance().keyboardHandler.setClipboard(address);
            this.copiedAt = Util.getMillis();
            DiscoverList.this.lastClicked = null;
         } else {
            long now = Util.getMillis();
            if (DiscoverList.this.lastClicked == this && now - DiscoverList.this.lastClickedAt <= 400L) {
               DiscoverList.LOGGER.debug("Double click on the card of {}", address);
               DiscoverList.this.lastClicked = null;
               this.join();
            } else {
               DiscoverList.this.lastClicked = this;
               DiscoverList.this.lastClickedAt = now;
               DiscoverList.this.setSelected(this);
               DiscoverList.this.setFocused(this);
               DiscoverList.this.screen.setFocused(DiscoverList.this);
            }
         }
      }

      public boolean mouseClicked(double x,double y,int button) {
         if (button == 0) {
            this.click(x, y, this.parts());
         }

         return true;
      }

      public boolean keyPressed(int key,int scan,int mods) {
         return (mods&1)!=0 && key!=257 && key!=32 ? false : super.keyPressed(key,scan,mods);
      }
   }
}
