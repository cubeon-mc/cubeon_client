package net.cubeonclient.client.account;

import com.cubeon.client.ui.ClientUi;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntSupplier;
import net.cubeonclient.core.account.LauncherAccounts;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.input.MouseButtonEvent;

public final class AccountDropdown extends AccountSwitcher {
   private static final int BUTTON_Y = 18;
   private static final int BUTTON_H = 60;
   private static final int MAX_ROWS = 6;
   private static final int GREEN = -12723068;
   private static final AccountDropdown.Metrics LIST = new AccountDropdown.Metrics(
      24, 440, 76, 10, 14, 16, 52, 20.0F, 15.0F, 14.0F, 28, 22, 110, 16.0F, 15, 14.0F, 30, 18, 14
   );
   private static final AccountDropdown.Metrics CANVAS = new AccountDropdown.Metrics(
      36, 340, 58, 8, 10, 11, 36, 16.0F, 13.0F, 12.0F, 24, 18, 96, 14.0F, 10, 12.0F, 24, 16, 12
   );
   private final List<int[]> rowBoxes = new ArrayList<>();
   private final List<LauncherAccounts.Account> rowAccounts = new ArrayList<>();
   private final int[] panelBox = new int[4];
   private boolean canvas;
   private LauncherAccounts.Account pending;
   private float scroll;
   private float scrollTarget;
   private long scrolledAt;
   private long openedAt;
   private long closingAt;
   private boolean closed;
   private static int[] headerPixels;
   public static volatile IntSupplier headerRight;
   private static float arrowFrom;
   private static float arrowTo;
   private static long arrowAt;

   public AccountDropdown(Screen parent) {
      super(parent);
   }

   public static void install() {
      MultiplayerAccountButton.painter = AccountDropdown::paintHeaderButton;
   }

   private static void enter(GuiGraphicsExtractor g) {
      g.pose().pushMatrix();
      g.pose().scale(0.33333334F, 0.33333334F);
      Fx.sync(g);
   }

   private static String userName() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getUser() == null ? "Player" : mc.getUser().getName();
   }

   private static UUID userId() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getUser() == null ? null : mc.getUser().getProfileId();
   }

   private static int buttonWidth(String name) {
      return 62 + Fx.textW(name, 20.0F, true) + 12 + 16 + 14;
   }

   private static float easeOut(float t) {
      float left = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - left * left * left;
   }

   private static float arrowTurn(boolean open) {
      long now = System.nanoTime();
      float target = open ? 1.0F : 0.0F;
      if (arrowTo != target) {
         arrowFrom = arrowValue(now);
         arrowTo = target;
         arrowAt = now;
      }

      return arrowValue(now);
   }

   private static float arrowValue(long now) {
      return arrowFrom + (arrowTo - arrowFrom) * easeOut((float)(now - arrowAt) / 1.6E8F);
   }

   private static void paintHeaderButton(Button button, GuiGraphicsExtractor g, int mouseX, int mouseY) {
      enter(g);
      String name = userName();
      int guiWidth = (buttonWidth(name) + 2) / 3;
      IntSupplier elsewhere = headerRight;
      int right = elsewhere != null ? elsewhere.getAsInt() : Minecraft.getInstance().getWindow().getGuiScaledWidth() - 8;
      if (button.getWidth() != guiWidth || button.getX() != right - guiWidth) {
         button.setWidth(guiWidth);
         button.setX(right - guiWidth);
      }

      boolean open = Minecraft.getInstance().gui.screen() instanceof AccountDropdown list && list.closingAt == 0L;
      drawButton(g, button.getX() * 3, button.getY() * 3, guiWidth * 3, name, !open && button.isHoveredOrFocused(), open);
      headerPixels = Fx.pixels(g, button.getX() * 3, button.getY() * 3, guiWidth * 3, 60);
      g.pose().popMatrix();
   }

   private static void drawButton(GuiGraphicsExtractor g, int x, int y, int w, String name, boolean hover, boolean open) {
      Fx.titlePlate(g, x, y, w, 60, 14, Fx.anim("account-button", open || hover, 120));
      Fx.face(g, userId(), x + 14, y + 12, 36);
      Fx.text(g, name, x + 14 + 36 + 12, y + 30.0F, 20.0F, true, -1);
      Fx.icon(g, "\ue5cc", x + w - 14 - 8, y + 30.0F, 22.0F, -6052957, 90.0F - 180.0F * arrowTurn(open), 1.0F);
   }

   @Override
   protected void init() {
   }

   public void resize(int width, int height) {
      Screen parent = this.parentScreen();
      if (parent != null) {
         parent.resize(width, height);
      }

      super.resize(this.minecraft.getWindow().getGuiScaledWidth(), this.minecraft.getWindow().getGuiScaledHeight());
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Screen parent = this.parentScreen();
      if (parent != null) {
         parent.extractBackground(g, -1, -1, delta);
      } else {
         super.extractBackground(g, mouseX, mouseY, delta);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Screen parent = this.parentScreen();
      if (parent != null) {
         parent.extractRenderState(g, -1, -1, delta);
      }

      g.nextStratum();
      this.canvas = parent instanceof TitleScreen || parent instanceof PauseScreen;
      if (this.canvas) {
         Fx.Canvas c = Fx.begin(g, mouseX, mouseY);

         try {
            this.draw(g, CANVAS, parent, c.w, c.mx, c.my);
         } finally {
            Fx.end(g);
         }
      } else {
         enter(g);

         try {
            this.draw(g, LIST, parent, this.width * 3, mouseX * 3, mouseY * 3);
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   private void draw(GuiGraphicsExtractor g, AccountDropdown.Metrics m, Screen parent, int w, int mx, int my) {
      long now = System.nanoTime();
      if (this.openedAt == 0L) {
         this.openedAt = now;
      }

      float appear = easeOut((float)(now - this.openedAt) / 1.6E8F);
      float alpha = this.closingAt == 0L ? appear : appear * (1.0F - easeOut((float)(now - this.closingAt) / 1.2E8F));
      if (!(alpha <= 0.004F)) {
         if (!this.isBusy() || this.isSwitched()) {
            this.pending = null;
         }

         int panelX;
         int panelY;
         if (this.canvas) {
            int[] tile = LauncherRenderer.profileDesign;
            panelX = tile == null ? w - m.edge() - m.panelW() : tile[0];
            panelY = tile == null ? 94 : tile[1] + tile[3] + 10;
         } else if (parent instanceof JoinMultiplayerScreen) {
            float perPixel = 3.0F / this.minecraft.getWindow().getGuiScale();
            int[] at = headerPixels;
            panelX = at == null ? w - m.edge() - m.panelW() : Math.round((at[0] + at[2]) * perPixel) - m.panelW();
            panelY = at == null ? 88 : Math.round((at[1] + at[3]) * perPixel) + 10;
         } else {
            float perPixel = 3.0F / this.minecraft.getWindow().getGuiScale();
            int[] tile = LauncherRenderer.profilePixels;
            panelX = tile == null ? w - m.edge() - m.panelW() : Math.round(tile[0] * perPixel);
            panelY = tile == null ? 100 : Math.round((tile[1] + tile[3]) * perPixel) + 10;
         }

         panelX = Math.max(m.edge(), Math.min(w - m.edge() - m.panelW(), panelX));
         boolean locked = !(this.minecraft instanceof AccountIdentity identity && identity.cubeonclient$isDisconnected());
         String me = userName();
         List<LauncherAccounts.Account> shown = new ArrayList<>();
         if (locked) {
            LauncherAccounts.Account self = new LauncherAccounts.Account();
            self.username = me;
            self.uuid = userId() == null ? null : userId().toString();
            self.accountType = "";
            shown.add(self);
         } else {
            shown.addAll(this.accountList());
         }

         String status = this.statusText();
         int tone = 0;
         String note;
         if (locked) {
            note = "Leave the server first to switch account.";
         } else if (status.contains("loading")) {
            note = "Loading accounts…";
         } else if (!status.startsWith("Choose") && !status.startsWith("Authorizing")) {
            note = status;
            tone = !status.startsWith("Switched") ? 2 : (status.contains("—") ? 0 : 1);
         } else {
            note = shown.isEmpty() ? "No accounts saved in the launcher." : null;
         }

         int rows = shown.size();
         int innerW = m.panelW() - m.pad() * 2;
         int pitch = m.rowH() + m.gap();
         int viewRows = Math.min(rows, 6);
         int viewH = viewRows * m.rowH() + Math.max(0, viewRows - 1) * m.gap();
         int furthest = Math.max(0, rows * m.rowH() + Math.max(0, rows - 1) * m.gap() - viewH);
         double seconds = this.scrolledAt == 0L ? 0.0 : Math.min(0.1, (now - this.scrolledAt) / 1.0E9);
         this.scrolledAt = now;
         this.scrollTarget = Math.max(0.0F, Math.min(furthest, this.scrollTarget));
         this.scroll = this.scroll + (this.scrollTarget - this.scroll) * (float)(1.0 - Math.exp(-seconds / 0.06));
         if (Math.abs(this.scrollTarget - this.scroll) < 0.25F) {
            this.scroll = this.scrollTarget;
         }

         this.scroll = Math.max(0.0F, Math.min(furthest, this.scroll));
         List<String> noteLines = note == null ? List.of() : Fx.wrap(note, innerW - 32, m.note(), false, 2);
         int noteLine = Math.round(m.note() * 1.4F);
         int noteH = noteLines.isEmpty() ? 0 : m.notePad() * 2 + noteLines.size() * noteLine;
         int panelH = m.pad() + viewH + (noteH == 0 ? 0 : (rows > 0 ? m.gap() : 0) + noteH) + m.footRoom() + m.pad();
         this.panelBox[0] = panelX;
         this.panelBox[1] = panelY;
         this.panelBox[2] = m.panelW();
         this.panelBox[3] = panelH;
         g.pose().pushMatrix();
         g.pose().translate(0.0F, -(1.0F - appear) * 6.0F);
         Fx.flat(g, panelX, panelY, m.panelW(), panelH, m.radius(), Fx.fade(-435088875, alpha), Fx.fade(-14013132, alpha));
         this.rowBoxes.clear();
         this.rowAccounts.clear();
         int x = panelX + m.pad();
         int top = panelY + m.pad();
         boolean clipped = furthest > 0;
         if (clipped) {
            g.enableScissor(x, top, x + innerW, top + viewH);
         }

         UUID mine = userId();
         boolean knownById = false;
         if (mine != null) {
            for (LauncherAccounts.Account account : shown) {
               if (mine.equals(parse(account.uuid))) {
                  knownById = true;
                  break;
               }
            }
         }

         for (int i = 0; i < rows; i++) {
            LauncherAccounts.Account account = shown.get(i);
            int y = top + i * pitch - Math.round(this.scroll);
            int seenTop = Math.max(y, top);
            int seenBottom = Math.min(y + m.rowH(), top + viewH);
            if (seenBottom > seenTop) {
               UUID face = parse(account.uuid);
               boolean current = knownById ? mine.equals(face) : me.equals(account.username);
               boolean signingIn = this.pending != null && this.pending == account;
               boolean clickable = !locked && !this.isBusy() && !current && this.closingAt == 0L;
               boolean hover = clickable && Fx.in(mx, my, x, seenTop, innerW, seenBottom - seenTop);
               if (current) {
                  Fx.flat(g, x, y, innerW, m.rowH(), m.rowRadius(), Fx.fade(-435088875, alpha), Fx.fade(-1929411283, alpha));
                  Fx.round(g, x + 1, y + 1, innerW - 2, m.rowH() - 2, m.rowRadius() - 1, Fx.fade(352290093, alpha));
               } else {
                  Fx.titlePlate(g, x, y, innerW, m.rowH(), m.rowRadius(), Fx.anim("account-row:" + account.username, hover, 120), alpha);
               }

               Fx.face(g, face == null && current ? userId() : face, x + m.inset(), y + (m.rowH() - m.face()) / 2, m.face(), alpha);
               int textX = x + m.inset() + m.face() + m.inset();
               Fx.text(
                  g,
                  Fx.fit(account.username, innerW - (textX - x) - m.chipRoom(), m.name(), true),
                  textX,
                  y + m.rowH() * 0.37F,
                  m.name(),
                  true,
                  Fx.fade(-1, alpha)
               );
               String kind = signingIn
                  ? "Signing in…"
                  : ("OFFLINE".equals(account.accountType) ? "Local account" : (locked ? "Signed in" : "Microsoft account"));
               Fx.text(g, kind, textX, y + m.rowH() * 0.685F, m.kind(), false, Fx.fade(-6052957, alpha));
               int chipRight = x + innerW - m.inset();
               if (signingIn) {
                  chip(g, m, "Switching…", chipRight, y, Fx.fade(-14539220, alpha), Fx.fade(-2236963, alpha));
               } else if (current) {
                  chip(g, m, "Playing", chipRight, y, Fx.fade(608033924, alpha), Fx.fade(-12723068, alpha));
               } else if (hover) {
                  chip(g, m, "Switch", chipRight, y, Fx.fade(ClientUi.ACCENT_HI, alpha), Fx.fade(ClientUi.ON_ACCENT, alpha));
               }

               if (this.isBusy() && !signingIn && !current) {
                  Fx.round(g, x, y, innerW, m.rowH(), m.rowRadius(), Fx.fade(-2146496493, alpha));
               }

               if (clickable) {
                  this.rowBoxes.add(new int[]{x, seenTop, innerW, seenBottom - seenTop});
                  this.rowAccounts.add(account);
               }
            }
         }

         if (clipped) {
            g.disableScissor();
         }

         int y = top + (rows == 0 ? 0 : viewH + m.gap());
         if (noteH > 0) {
            int fill = tone == 2 ? 0x20FF5F5F : (tone == 1 ? 524147844 : 352321535);
            int edge = tone == 2 ? 0x66FF5F5F : (tone == 1 ? 1715330180 : 872415231);
            int ink = tone == 2 ? 0xFFFFA8A8 : (tone == 1 ? -7345739 : -4671304);
            Fx.box(g, x, y, innerW, noteH, m.rowRadius(), Fx.fade(fill, alpha), Fx.fade(edge, alpha));

            for (int i = 0; i < noteLines.size(); i++) {
               Fx.text(g, noteLines.get(i), x + 16, y + m.notePad() + noteLine * (i + 0.5F), m.note(), false, Fx.fade(ink, alpha));
            }

            y += noteH + m.gap();
         }

         Fx.text(g, "Add or remove accounts in the launcher.", x + 4, y + m.footRoom() * 0.4F, m.foot(), false, Fx.fade(-6052957, alpha));
         g.pose().popMatrix();
      }
   }

   private static void chip(GuiGraphicsExtractor g, AccountDropdown.Metrics m, String label, int rightX, int rowY, int fill, int color) {
      int w = Fx.textW(label, m.chip(), true) + m.chipPad();
      Fx.round(g, rightX - w, rowY + (m.rowH() - m.chipH()) / 2, w, m.chipH(), 9, fill);
      Fx.textCentered(g, label, rightX - w / 2.0F, rowY + m.rowH() / 2.0F, m.chip(), true, color);
   }

   private static UUID parse(String uuid) {
      try {
         if (uuid == null) {
            return null;
         }

         String id = uuid.trim();
         if (id.length() == 32) {
            id = id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-" + id.substring(16, 20) + "-" + id.substring(20);
         }

         return UUID.fromString(id);
      } catch (IllegalArgumentException malformed) {
         return null;
      }
   }

   private int layoutX(double guiX) {
      return this.canvas ? Fx.designMouseX(guiX) : (int)Math.round(guiX * 3.0);
   }

   private int layoutY(double guiY) {
      return this.canvas ? Fx.designMouseY(guiY) : (int)Math.round(guiY * 3.0);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (this.closingAt != 0L) {
         return true;
      }

      int mx = this.layoutX(event.x());
      int my = this.layoutY(event.y());

      for (int i = 0; i < this.rowBoxes.size(); i++) {
         int[] box = this.rowBoxes.get(i);
         if (event.button() == 1 && Fx.in(mx, my, box[0], box[1], box[2], box[3])) {
            MenuShell.click();
            this.pending = this.rowAccounts.get(i);
            this.select(this.pending);
            return true;
         }
      }

      if (!Fx.in(mx, my, this.panelBox[0], this.panelBox[1], this.panelBox[2], this.panelBox[3])) {
         this.onClose();
      }

      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (!this.isBusy()) {
         AccountDropdown.Metrics m = this.canvas ? CANVAS : LIST;
         this.scrollTarget = this.scrollTarget - (float)(vertical * (m.rowH() + m.gap()) * 0.75);
      }

      return true;
   }

   @Override
   public void onClose() {
      if (this.closingAt == 0L) {
         this.closingAt = System.nanoTime();
      }
   }

   public void tick() {
      super.tick();
      if (!this.closed && this.closingAt != 0L && System.nanoTime() - this.closingAt >= 120000000L) {
         this.closed = true;
         super.onClose();
      }
   }

   private record Metrics(
      int edge,
      int panelW,
      int rowH,
      int gap,
      int pad,
      int inset,
      int face,
      float name,
      float kind,
      float chip,
      int chipH,
      int chipPad,
      int chipRoom,
      float note,
      int notePad,
      float foot,
      int footRoom,
      int radius,
      int rowRadius
   ) {
   }
}
