package net.cubeonclient.hud.discover;

import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.cubeonclient.client.account.MultiplayerAccountButton;
import net.cubeonclient.core.discover.DiscoverFeed;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.RoundPicture;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.servers.Leave;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.cubeonclient.hud.port.KeyEvent;
import net.cubeonclient.hud.port.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoverServersScreen extends JoinMultiplayerScreen {
   public static final Component TITLE = Component.literal("Discover Servers");
   private static final Component INTRO = Component.literal("Find your next server and start playing.");
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Discover");
   private static final List<Component> LOADING = List.of(Component.literal("Loading servers..."));
   private static final List<Component> EMPTY = List.of(Component.literal("No servers to show right now."));
   private static final List<Component> FAILED = List.of(
      Component.literal("Couldn't load the server list."), Component.literal("Check your connection and press Refresh.")
   );
   private static final int PAGE = -15921905;
   private static final int BAR = -15461353;
   private static final int BAR_LINE = -12369083;
   private static final int PICTURE_LINE = -14277077;
   private static final int TITLE_COLOR = -1;
   private static final int INTRO_COLOR = -2039584;
   private static final int NOTICE_COLOR = -5592406;
   private static final int OUTLINE = -12369083;
   private static final int DIM = -16184820;
   private static final RoundPicture PICTURE = new RoundPicture(
      new ResourceLocation("cubeon-client", "textures/gui/discover/hero.png"), "discover_header"
   );
   private static final ResourceLocation TROPHY = new ResourceLocation("cubeon-client", "textures/gui/discover/trophy.png");
   private static final int TROPHY_SIZE = 24;
   private static final int TITLE_HEIGHT = 16;
   private static final int ROOM = 12;
   private static final float TALL = 0.85F;
   private static final float TALL_BEFORE = 0.8F;
   private static final int FOOTER_ROOM = 13;
   private static final int BUTTON_GAP = 4;
   private final Screen parent;
   private final boolean refreshed;
   private DiscoverServerList servers = new DiscoverServerList(this.minecraft);
   private DiscoverList list;
   private DiscoverButton joinButton;
   private DiscoverButton refreshButton;
   private DiscoverButton backButton;
   private DiscoverWebsiteButton websiteButton;
   private MultiplayerAccountButton accountButton;
   private int boxX;
   private int boxY;
   private int boxWidth;
   private int boxHeight;
   private int pictureHeight;
   private float buttonSize = 1.0F;
   private int footer = 33;
   private List<Component> notice = LOADING;
   private boolean filled;
   private boolean away;

   public DiscoverServersScreen(Screen parent) {
      this(parent, false);
   }

   private DiscoverServersScreen(Screen parent, boolean refreshed) {
      super(parent);
      this.parent = parent;
      this.refreshed = refreshed;
   }

   public Component getTitle() {
      return TITLE;
   }

   private void measure() {
      int cards = Math.max(540, Math.min(660, this.width - 46));
      this.boxWidth = cards + 20 + 2;
      Window window = this.minecraft.getWindow();
      int unit = Math.max(1, (int)window.getGuiScale());
      int own = window.calculateScale((Integer)this.minecraft.options.guiScale().get(), this.minecraft.isEnforceUnicode());
      int fits = cards * unit / 308;
      this.buttonSize = (float)Math.max(unit, Math.min(own, fits)) / unit;
      this.footer = Math.round(20.0F * this.buttonSize) + 13;
      int before = this.tall(0.8F);
      this.boxHeight = this.tall(0.85F);
      this.boxX = (this.width - this.boxWidth) / 2;
      this.boxY = (this.height - this.boxHeight) / 2;
      this.pictureHeight = Math.max(64, Math.min(84, Math.round(before * 0.17F))) + this.boxHeight - before;
   }

   private int tall(float share) {
      return Math.max(200, Math.min(this.height - 24, Math.round(this.height * share)));
   }

   private int listTop() {
      return this.boxY + 1 + this.pictureHeight;
   }

   private int listHeight() {
      return this.boxHeight - 2 - this.pictureHeight - this.footer;
   }

   int accountRight() {
      return this.boxX + this.boxWidth - 1 - 8;
   }

   protected void init() {
      this.measure();
      this.list = (DiscoverList)this.addRenderableWidget(new DiscoverList(this, this.minecraft, this.boxWidth - 2, this.listHeight(), this.listTop()));
      this.serverSelectionList = this.list;
      this.joinButton = (DiscoverButton)this.addRenderableWidget(
         new DiscoverButton(Component.translatable("selectServer.select"), button -> this.joinSelected())
      );
      this.refreshButton = (DiscoverButton)this.addRenderableWidget(
         new DiscoverButton(Component.translatable("selectServer.refresh"), button -> this.refresh())
      );
      this.backButton = (DiscoverButton)this.addRenderableWidget(new DiscoverButton(CommonComponents.GUI_BACK, button -> this.onClose()));
      this.websiteButton = (DiscoverWebsiteButton)this.addRenderableWidget(new DiscoverWebsiteButton());
      this.accountButton = (MultiplayerAccountButton)this.addRenderableWidget(new MultiplayerAccountButton(this));
      this.repositionElements();
      this.onSelectedChange();
      CompletableFuture<DiscoverFeed.Listing> loading = DiscoverFeed.shared().load(this.refreshed);
      DiscoverFeed.Listing ready = loading.getNow(null);
      if (ready != null) {
         this.show(ready);
      } else {
         loading.thenAcceptAsync(this::show, this.minecraft).exceptionally(problem -> {
            LOGGER.error("The Discover Servers list could not be shown", problem);
            return null;
         });
      }
   }

   private void show(DiscoverFeed.Listing listing) {
      List<DiscoverFeed.Server> ordered = new ArrayList<>(listing.servers());
      ordered.sort(
         Comparator.<DiscoverFeed.Server, Boolean>comparing(serverx -> !serverx.featured())
            .thenComparingInt(serverx -> serverx.rank() > 0 ? serverx.rank() : Integer.MAX_VALUE)
      );
      DiscoverServerList rows = new DiscoverServerList(this.minecraft);

      for (DiscoverFeed.Server server : ordered) {
         rows.fill(new ServerData(server.name(), server.address(), false), server);
      }

      this.filled = true;
      this.servers = rows;
      this.notice = listing.failed() ? FAILED : (rows.size() == 0 ? EMPTY : null);
      if (this.list != null) {
         this.list.setSelected((Entry)null);
         this.list.updateOnlineServers(rows);
         this.list.setScrollAmount(0.0);
      }

      this.onSelectedChange();
   }

   protected void repositionElements() {
      this.measure();
      if (this.list != null) {
         super.repositionElements();
         this.list.updateSizeAndPosition(this.boxWidth - 2, this.listHeight(), this.boxX + 1, this.listTop());
         this.joinButton.size(this.buttonSize);
         this.refreshButton.size(this.buttonSize);
         this.backButton.size(this.buttonSize);
         int step = this.joinButton.getWidth() + Math.round(4.0F * this.buttonSize);
         int x = this.boxX + (this.boxWidth - (2 * step + this.joinButton.getWidth())) / 2;
         int y = this.boxY + this.boxHeight - 1 - this.footer + (this.footer - this.joinButton.getHeight()) / 2;
         this.joinButton.setPosition(x, y);
         this.refreshButton.setPosition(x + step, y);
         this.backButton.setPosition(x + 2 * step, y);
         this.accountButton.setPosition(this.accountRight() - this.accountButton.getWidth(), this.boxY + 1 + 6);
         this.websiteButton.setPosition(this.boxX + 1 + 8, this.boxY + 1 + 6);
      }
   }

   public void resize(net.minecraft.client.Minecraft client,int width,int height) {
      if (!DiscoverScale.holds(this)) {
         super.resize(client,width,height);
      } else {
         DiscoverScale.apply();
         Window window = this.minecraft.getWindow();
         super.resize(client,window.getGuiScaledWidth(),window.getGuiScaledHeight());
      }
   }

   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      MenuShell.backdrop(graphics);
      
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      int dim = (int)Math.round(255.0 * ClientPreferences.number("menu_dim", 40.0, 0.0, 80.0) / 100.0);
      if (dim > 0) {
         graphics.fill(0, 0, this.width, this.height, Fx.alpha(-16184820, dim));
      }

      this.frame(graphics);
      super.render(graphics, mouseX, mouseY, delta);
      List<Component> lines = this.notice;
      if (lines != null && this.list != null) {
         int y = this.list.getY() + (this.list.getHeight() - lines.size() * (9 + 2)) / 2;

         for (Component line : lines) {
            graphics.drawCenteredString(this.font, line, this.boxX + this.boxWidth / 2, y, -5592406);
            y += 9 + 2;
         }
      }
   }

   private void frame(GuiGraphics graphics) {
      int[] box = Fx.pixels(graphics, this.boxX, this.boxY, this.boxWidth, this.boxHeight);
      Fx.begin(graphics, 0.0, 0.0);
      float canvas = Math.max(0.01F, Fx.pixels(graphics, 0, 0, 1024, 1)[2] / 1024.0F);
      Fx.shadow(graphics, Math.round(box[0] / canvas), Math.round(box[1] / canvas), Math.round(box[2] / canvas), Math.round(box[3] / canvas), 20);
      Fx.end(graphics);
      int unit = Math.max(1, (int)this.minecraft.getWindow().getGuiScale());
      int corner = Math.max(2, Math.round(20.0F * canvas / unit));
      int left = this.boxX + 1;
      int right = this.boxX + this.boxWidth - 1;
      int top = this.boxY + 1;
      Fx.round(graphics, this.boxX, this.boxY, this.boxWidth, this.boxHeight, corner, -12369083);
      Fx.round(graphics, left, top, this.boxWidth - 2, this.boxHeight - 2, corner - 1, -15921905);
      int bottom = top + this.pictureHeight;
      PICTURE.draw(graphics, left, top, this.boxWidth - 2, this.pictureHeight + corner, corner - 1, 255);
      graphics.fill(left, bottom, right, bottom + corner, -15921905);
      graphics.fill(left, bottom - 1, right, bottom, -14277077);
      int middle = this.boxX + this.boxWidth / 2;
      int block = 46 + 9 - 1;
      int y = top + (this.pictureHeight - 1 - block) / 2;
      net.cubeonclient.hud.port.ClassicDraw.blit(graphics, TROPHY, middle - 12, y, 0.0F, 0.0F, 24, 24, 24, 24);
      graphics.pose().pushPose();
      graphics.pose().translate(middle, y + 24 + 3, 0);
      graphics.pose().scale(2.0F, 2.0F, 1);
      graphics.drawCenteredString(this.font, TITLE, 0, 0, -1);
      graphics.pose().popPose();
      graphics.drawCenteredString(this.font, INTRO, middle, y + 24 + 3 + 16 + 3, -2039584);
      int bar = this.boxY + this.boxHeight - 1 - this.footer;
      Fx.round(graphics, left, bar, this.boxWidth - 2, this.footer, corner - 1, -15461353);
      graphics.fill(left, bar, right, bar + Math.min(this.footer - 1, corner), -15461353);
      graphics.fill(left, bar, right, bar + 1, -12369083);
   }

   public void tick() {
      this.getPinger().tick();
   }

   public void added() {
      DiscoverScale.hold(this);
      super.added();
      if (this.away && this.filled) {
         this.away = false;
         this.list.askAgain();
      }
   }

   public void removed() {
      super.removed();
      this.away = true;
      DiscoverScale.leaving(this);
   }

   public boolean mouseClicked(double x,double y,int button) { return mouseClicked(new MouseButtonEvent(x,y,new net.cubeonclient.hud.port.MouseButtonInfo(button,0)),false); }
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.list != null && event.button() == 0) {
         if (this.list.clicked(event.x(), event.y())) {
            return true;
         }

         LOGGER.debug(
            "Click at {}, {} met no card (list {} to {} across, {} to {} down, {} servers)",
            new Object[]{
               Math.round(event.x()),
               Math.round(event.y()),
               this.list.getX(),
               this.list.getRight(),
               this.list.getY(),
               this.list.getBottom(),
               this.list.children().size()
            }
         );
      }

      return super.mouseClicked(event.x(),event.y(),event.button());
   }

   public boolean keyPressed(int key,int scan,int mods) { return keyPressed(new KeyEvent(key,scan,mods)); }
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 1073741886) {
         this.refresh();
         return true;
      } else {
         return super.keyPressed(event.key(),event.scancode(),event.modifiers());
      }
   }

   public void join(ServerData server) {
      LOGGER.info("Joining {} from Discover Servers", server.ip);
      if (this.minecraft.level != null) {
         Leave.world(this.minecraft);
         ConnectScreen.startConnecting(new DiscoverServersScreen(new TitleScreen()), this.minecraft, ServerAddress.parseString(server.ip), server, false);
      } else {
         ConnectScreen.startConnecting(this,minecraft,ServerAddress.parseString(server.ip),server,false);
      }
   }

   protected void onSelectedChange() {
      if (this.joinButton != null) {
         this.joinButton.active = this.list != null && this.list.getSelected() != null;
      }
   }

   public ServerList getServers() {
      return this.servers;
   }

   private void joinSelected() {
      Entry selected = (Entry)this.list.getSelected();
      if (selected != null) {
         if(selected instanceof net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry online)join(online.getServerData());
      }
   }

   private void refresh() {
      this.minecraft.setScreen(new DiscoverServersScreen(this.parent, true));
   }
}
