package net.cubeonclient.hud.gui.screens;

import com.cubeon.client.ui.MenuLayout;
import com.cubeon.client.Bridge;
import com.cubeon.client.skins.RemoteSkinTexture;
import com.cubeon.client.skins.RemoteSkins;
import com.cubeon.client.ui.ClientUi;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.cubeonclient.core.account.SocialModel;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.FxDialog;
import net.cubeonclient.hud.gui.FxField;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.Motion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class SocialsScreen extends Screen implements MenuShell.MenuPage {
   private static final int LEFT_W = MenuLayout.CHAT_RAIL_W;
   private static final int PAD = MenuLayout.CHAT_PAD;
   private static final int FIELD_H = MenuLayout.CHAT_FIELD_H;
   private static final int ROW_H = MenuLayout.CHAT_ROW_H;
   private static final int ROW_GAP = MenuLayout.CHAT_ROW_GAP;
   private static final int CONTROL_GAP = MenuLayout.CHAT_CONTROL_GAP;
   private static final int HEADER_H = MenuLayout.CHAT_HEADER_H;
   private static final int PAGE_W = 38;
   private static final int PAGE_H = 26;
   private static final int AVATAR_SIZE = MenuLayout.CHAT_AVATAR;
   private static final int CLOSE_SIZE = 32;
   private static final int LINE_H = MenuLayout.CHAT_LINE_H;
   private static final int MESSAGE_TEXT = MenuLayout.CHAT_TEXT;
   private static final int BUBBLE_X_PAD = MenuLayout.CHAT_BUBBLE_X;
   private static final int BUBBLE_Y_PAD = MenuLayout.CHAT_BUBBLE_Y;
   private static final int BUBBLE_GAP = MenuLayout.CHAT_BUBBLE_GAP;
   private static final int FIND_W = FIELD_H;
   private static final int DISMISS_W = ROW_H;
   private static final int SEND_W = MenuLayout.CHAT_SEND_W;
   private static final int EARLIER_W = 82;
   private static final String REMOVE_LABEL = "Remove";
   private static final int REMOVE_H = 26;
   private final Screen openedOver;
   private final ExecutorService workers;
   private final SocialModel model;
   private final Map<String, String> drafts = new HashMap<>();
   private String draftOwner;
   private String findNote = "";
   private String findNoteFor = "";
   private FxDialog dialog;
   private final FxField query = new FxField(32);
   private final FxField draft = new FxField(4000).multiline();
   private int friendPage;
   private List<JsonObject> drawnFriends = List.of();
   private boolean drawnSearchResults;
   private double pageWheel;
   private final Motion.Scroll scroll = new Motion.Scroll();
   private int revision = -1;
   private boolean tailVisible = true;
   private boolean editorKeyArmed;
   private List<Bubble> bubbleCache = List.of();
   private List<JsonObject> bubbleMessages;
   private int bubbleWidth;
   private int historyHeight;

   public SocialsScreen(Screen parent) {
      super(Component.literal("Cubeon Friends & Chat"));
      this.openedOver = MenuShell.isMenu(parent) ? Minecraft.getInstance().gui.screen() : parent;
      this.workers = Executors.newSingleThreadExecutor(task -> {
         Thread thread = new Thread(task, "CubeOnClient-Social");
         thread.setDaemon(true);
         return thread;
      });
      this.model = new SocialModel(Bridge.get(), this.workers, task -> Minecraft.getInstance().execute(task));
      this.draft.onChange(text -> {
         String limited = SocialModel.limitDraft(text);
         if (!limited.equals(text)) {
            this.draft.set(limited);
         }
      });
   }

   public static void open(Screen parent) {
      Screen current = Minecraft.getInstance().gui.screen();
      SocialsScreen next = new SocialsScreen(parent);
      if (MenuShell.isMenu(current)) {
         MenuShell.go(next);
      } else {
         Minecraft.getInstance().gui.setScreen(next);
      }
   }

   public void added() {
      super.added();
      MenuShell.added(this.openedOver);
   }

   private static int contentX(Fx.Canvas c) {
      return MenuShell.contentX(c);
   }

   private static int contentW() {
      return MenuShell.contentW();
   }

   private int closeX(Fx.Canvas c) {
      return contentX(c) + contentW() - CLOSE_SIZE;
   }

   private int closeY(Fx.Canvas c) {
      return MenuShell.barY(c) + (MenuShell.BAR_H - CLOSE_SIZE) / 2;
   }

   private int rightX(Fx.Canvas c) {
      return contentX(c) + LEFT_W + 1;
   }

   private int rightW() {
      return contentW() - LEFT_W - 1;
   }

   private int listY(Fx.Canvas c) {
      return MenuShell.bodyY(c) + PAD + FIELD_H + 26;
   }

   private int pagerY(Fx.Canvas c) {
      return MenuShell.bodyY(c) + MenuShell.bodyH() - PAD - PAGE_H;
   }

   private int listBottom(Fx.Canvas c) {
      return this.pagerY(c) - CONTROL_GAP;
   }

   private int friendRows(Fx.Canvas c) {
      return Math.max(1, (this.listBottom(c) - this.listY(c) + ROW_GAP) / (ROW_H + ROW_GAP));
   }

   private int rowY(Fx.Canvas c, int row) {
      return this.listY(c) + row * (ROW_H + ROW_GAP);
   }

   private boolean searching() {
      return !this.model.results.isEmpty() || this.model.searched != null;
   }

   private List<JsonObject> friendList() {
      return this.searching() ? this.model.results : this.model.friends;
   }

   private int removeW() {
      return Fx.textW(REMOVE_LABEL, 13.0F, false) + 18;
   }

   private int removeX(Fx.Canvas c) {
      return this.rightX(c) + this.rightW() - PAD - this.removeW();
   }

   private int removeY(Fx.Canvas c) {
      return MenuShell.bodyY(c) + (HEADER_H - REMOVE_H) / 2;
   }

   private int friendPages(Fx.Canvas c) {
      int rows = this.friendRows(c);
      return Math.max(1, (this.friendList().size() + rows - 1) / rows);
   }

   private boolean hasNextPage(Fx.Canvas c) {
      return this.friendPage + 1 < this.friendPages(c);
   }

   private int messagesY(Fx.Canvas c) {
      return MenuShell.bodyY(c) + HEADER_H + CONTROL_GAP;
   }

   private int messagesBottom(Fx.Canvas c) {
      return this.composerY(c) - CONTROL_GAP;
   }

   private List<Bubble> bubbles(int width) {
      if (this.bubbleMessages == this.model.messages && this.bubbleWidth == width) {
         return this.bubbleCache;
      }

      int widest = Math.min(560, Math.max(40, width * 7 / 10));
      List<Bubble> bubbles = new ArrayList<>();
      int total = 0;
      for (JsonObject message : this.model.messages) {
         boolean outgoing = this.model.owner.equals(SocialModel.text(message, "senderId"));
         String text = SocialModel.text(message, "text").replace('§', '?');
         List<String> lines = new ArrayList<>();
         for (String paragraph : text.split("\\R", -1)) {
            lines.addAll(paragraph.isEmpty() ? List.of("") : Fx.wrap(paragraph, widest - 2 * BUBBLE_X_PAD, MESSAGE_TEXT, false, 80));
         }
         int textWidth = lines.stream().mapToInt(line -> Fx.textW(line, MESSAGE_TEXT, false)).max().orElse(0);
         int bubbleWidth = Math.max(28, textWidth + 2 * BUBBLE_X_PAD);
         int bubbleHeight = lines.size() * LINE_H + 2 * BUBBLE_Y_PAD;
         bubbles.add(new Bubble(List.copyOf(lines), outgoing, bubbleWidth, bubbleHeight));
         total += bubbleHeight + BUBBLE_GAP;
      }

      this.bubbleMessages = this.model.messages;
      this.bubbleWidth = width;
      this.bubbleCache = List.copyOf(bubbles);
      this.historyHeight = Math.max(0, total - BUBBLE_GAP);
      return this.bubbleCache;
   }

   private float maxScroll(Fx.Canvas c) {
      this.bubbles(this.rightW() - 2 * PAD);
      return Math.max(0, this.historyHeight - (this.messagesBottom(c) - this.messagesY(c)));
   }

   private boolean canSend() {
      return this.model.selected != null && !this.model.unavailable && !this.model.reconnecting && !this.model.sending() && SocialModel.validMessage(this.draft.text());
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      MenuShell.backdrop(graphics);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Fx.Canvas c = Fx.begin(g, mouseX, mouseY);
      MenuShell.dialogOpen(this.dialog != null);
      MenuShell.drawFrame(g, c, MenuShell.Page.FRIENDS);
      MenuShell.beginPage(g, c);
      int x = contentX(c);
      MenuShell.beginRow(g, -1);
      int mid = MenuShell.barY(c) + MenuShell.BAR_H / 2;
      Fx.text(g, "Friends & Chat", x + PAD, mid, 20, true, Fx.TEXT);
      String identity = this.model.identity();
      if (!identity.isEmpty()) {
         Fx.text(g, identity, x + PAD + Fx.textW("Friends & Chat", 20, true) + 16, mid, 14, false, Fx.TEXT_SOFT);
      }
      this.drawIcon(g, c, this.closeX(c), this.closeY(c), CLOSE_SIZE, Fx.Icons.CLOSE);
      MenuShell.endRow(g);
      RemoteSkins.context(Minecraft.getInstance().level);
      Fx.rect(g, this.rightX(c) - 1, MenuShell.bodyY(c), 1, MenuShell.bodyH(), Fx.PANEL_BORDER);
      MenuShell.beginRow(g, 0);
      this.drawFriends(g, c);
      MenuShell.endRow(g);
      MenuShell.beginRow(g, 1);
      this.drawConversation(g, c);
      MenuShell.endRow(g);
      MenuShell.endPage(g);
      if (this.dialog != null) {
         this.dialog.draw(g, c, MenuShell.panelX(c), MenuShell.panelY(c), MenuShell.PANEL_W, MenuShell.PANEL_H, 10);
         if (this.dialog.done()) {
            this.dialog = null;
         }
      }

      MenuShell.endFrame(g);
      Fx.end(g);
   }

   private void drawButton(GuiGraphicsExtractor g, Fx.Canvas c, int x, int y, int w, int h, String label, boolean enabled) {
      boolean hover = enabled && !MenuShell.closing() && Fx.in(c.mx, c.my, x, y, w, h);
      Fx.flat(g, x, y, w, h, 6, hover ? ClientUi.SELECTED : Fx.PANEL, hover ? Fx.GREEN : Fx.PANEL_BORDER);
      Fx.textCentered(g, label, x + w / 2.0F, y + h / 2.0F, 13, false, enabled ? Fx.TEXT : Fx.MUTED_LIGHT);
   }

   private void drawIcon(GuiGraphicsExtractor g, Fx.Canvas c, int x, int y, int size, String icon) {
      boolean hover = !MenuShell.closing() && Fx.in(c.mx, c.my, x, y, size, size);
      if (hover) Fx.round(g, x, y, size, size, 6, ClientUi.SELECTED);
      Fx.icon(g, icon, x + size / 2.0F, y + size / 2.0F, 16, hover ? Fx.TEXT : Fx.TEXT_SOFT);
   }

   private void drawAvatar(GuiGraphicsExtractor g, String name, String username, int x, int y, boolean online) {
      Identifier skin = RemoteSkinTexture.texture(username, RemoteSkins.getAvatar(username));
      if (skin == null) {
         Fx.round(g, x, y, AVATAR_SIZE, AVATAR_SIZE, 5, 0xFF2A3827);
         String initial = name.isBlank() ? "?" : new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT);
         Fx.textCentered(g, initial, x + AVATAR_SIZE / 2.0F, y + AVATAR_SIZE / 2.0F, 12, true, Fx.TEXT);
      } else {
         Fx.skinFace(g, skin, x, y, AVATAR_SIZE, 1.0F);
      }
      if (online) {
         int corner = AVATAR_SIZE - 6;
         Fx.round(g, x + corner - 1, y + corner - 1, 8, 8, 4, Fx.PANEL);
         Fx.round(g, x + corner, y + corner, 6, 6, 3, Fx.GREEN);
      }
   }

   private void drawFriends(GuiGraphicsExtractor g, Fx.Canvas c) {
      int ix = contentX(c) + PAD;
      int y = MenuShell.bodyY(c);
      int iw = LEFT_W - 2 * PAD;
      boolean results = this.searching();
      int fieldWidth = iw - FIND_W - CONTROL_GAP;
      int searchY = y + PAD;
      this.query.draw(g, ix, searchY, fieldWidth, FIELD_H, "Name or Cubeon ID",
         Fx.in(c.mx, c.my, ix, searchY, fieldWidth, FIELD_H), 14);
      this.drawIcon(g, c, ix + fieldWidth + CONTROL_GAP, searchY, FIND_W, results ? Fx.Icons.CLOSE : Fx.Icons.SEARCH);

      if (!this.findNote.isEmpty() && !this.query.text().equals(this.findNoteFor)) this.findNote = "";
      int labelY = this.listY(c) - 13;
      if (this.findNote.isEmpty()) {
         Fx.text(g, results ? "Search results" : "Friends", ix, labelY, 13, true, Fx.TEXT_SOFT);
      } else {
         Fx.text(g, Fx.fit(this.findNote, iw, 13, false), ix, labelY, 13, false, Fx.TEXT_SOFT);
      }

      List<JsonObject> list = this.friendList();
      int rows = this.friendRows(c);
      this.friendPage = Math.max(0, Math.min(this.friendPage, this.friendPages(c) - 1));
      int first = this.friendPage * rows;
      this.drawnFriends = list.subList(first, Math.min(list.size(), first + rows));
      this.drawnSearchResults = results;
      if (list.isEmpty()) {
         String line = results ? "Nobody found" : "No friends yet";
         Fx.textCentered(g, line, ix + iw / 2.0F, (this.listY(c) + this.listBottom(c)) / 2.0F, 14, false, Fx.TEXT_SOFT);
      }

      for (int i = 0; i < this.drawnFriends.size(); i++) {
         JsonObject entry = this.drawnFriends.get(i);
         JsonObject user = results ? entry : SocialModel.user(entry);
         String name = SocialModel.name(user);
         int ry = this.rowY(c, i);
         boolean accepted = !results && "ACCEPTED".equals(SocialModel.text(entry, "status"));
         boolean pending = !results && !accepted;
         boolean incoming = pending && SocialModel.flag(entry, "incoming");
         boolean selected = accepted && Objects.equals(this.model.selected, SocialModel.text(entry, "id"));
         int rw = pending ? iw - DISMISS_W - CONTROL_GAP : iw;
         boolean hover = (!pending || incoming) && Fx.in(c.mx, c.my, ix, ry, rw, ROW_H);
         if (selected || hover) Fx.round(g, ix, ry, rw, ROW_H, 5, selected ? 0xFF23381E : ClientUi.SURFACE_HI);
         this.drawAvatar(g, name, SocialModel.text(user, "minecraftUsername"), ix + 4, ry + (ROW_H - AVATAR_SIZE) / 2,
            accepted && SocialModel.flag(entry, "online"));

         String label = results ? "Add " + name : incoming ? "Accept " + name : pending ? "Pending · " + name : name;
         String unread = accepted ? SocialModel.text(entry, "unread") : "";
         if (unread.length() > 2) unread = "99+";
         boolean badge = !unread.isEmpty() && !"0".equals(unread);
         int bw = badge ? Math.max(18, Fx.textW(unread, 11, true) + 10) : 0;
         int tx = ix + AVATAR_SIZE + 12;
         Fx.text(g, Fx.fit(label, ix + rw - bw - 8 - tx, 14, false), tx, ry + ROW_H / 2.0F, 14, false, Fx.TEXT);
         if (badge) {
            int bx = ix + rw - bw - 4;
            Fx.round(g, bx, ry + 8, bw, 16, 6, Fx.GREEN);
            Fx.textCenteredTabular(g, unread, bx + bw / 2.0F, ry + ROW_H / 2.0F, 11, true, ClientUi.ON_ACCENT);
         }
         if (pending) this.drawIcon(g, c, ix + iw - DISMISS_W, ry, DISMISS_W, Fx.Icons.CLOSE);
      }

      int pages = this.friendPages(c);
      if (pages > 1) {
         int fy = this.pagerY(c);
         this.drawButton(g, c, ix, fy, PAGE_W, PAGE_H, "‹", this.friendPage > 0);
         Fx.textCentered(g, (this.friendPage + 1) + " / " + pages, ix + iw / 2.0F, fy + PAGE_H / 2.0F, 13, false, Fx.TEXT_SOFT);
         this.drawButton(g, c, ix + iw - PAGE_W, fy, PAGE_W, PAGE_H, "›", this.hasNextPage(c));
      }
   }

   private int earlierX(Fx.Canvas c) {
      return this.removeX(c) - EARLIER_W - CONTROL_GAP;
   }

   private void drawConversation(GuiGraphicsExtractor g, Fx.Canvas c) {
      int x = this.rightX(c);
      int y = MenuShell.bodyY(c);
      int w = this.rightW();
      int ix = x + PAD;
      int iw = w - 2 * PAD;
      if (this.model.selected == null) {
         String message = this.model.status.isEmpty() ? "Select a friend to chat" : this.model.status;
         Fx.textCentered(g, Fx.fit(message, iw, 15, false), x + w / 2.0F, y + MenuShell.bodyH() / 2.0F, 15, false, Fx.TEXT_SOFT);
         return;
      }

      this.drawAvatar(g, this.model.peerName, this.model.peerUsername, ix, y + (HEADER_H - AVATAR_SIZE) / 2, this.model.peerOnline);
      int nameX = ix + AVATAR_SIZE + 8;
      int actionsX = this.model.older ? this.earlierX(c) : this.removeX(c);
      Fx.text(g, Fx.fit(this.model.peerName, actionsX - nameX - CONTROL_GAP, 16, true), nameX, y + HEADER_H / 2.0F, 16, true, Fx.TEXT);
      if (this.model.older) {
         this.drawButton(g, c, actionsX, this.removeY(c), EARLIER_W, REMOVE_H, "Earlier", this.dialog == null);
      }
      this.drawButton(g, c, this.removeX(c), this.removeY(c), this.removeW(), REMOVE_H, REMOVE_LABEL, this.dialog == null);
      Fx.rect(g, ix, y + HEADER_H, iw, 1, Fx.PANEL_BORDER);

      List<Bubble> bubbles = this.bubbles(iw);
      int top = this.messagesY(c);
      int bottom = this.messagesBottom(c);
      float up = this.scroll.update(this.maxScroll(c));
      this.tailVisible = this.scroll.target() < 1.0F;
      Fx.clip(g, ix, top, iw, bottom - top);
      int by = Math.min(top, bottom - this.historyHeight) + Math.round(up);
      for (Bubble bubble : bubbles) {
         if (by >= bottom) break;
         if (by + bubble.height() > top) {
            int bx = bubble.outgoing() ? ix + iw - bubble.width() : ix;
            int fill = bubble.outgoing() ? MenuLayout.CHAT_OUTGOING : MenuLayout.CHAT_INCOMING;
            Fx.round(g, bx, by, bubble.width(), bubble.height(), 9, fill);
            for (int line = 0; line < bubble.lines().size(); line++) {
               Fx.text(g, bubble.lines().get(line), bx + BUBBLE_X_PAD,
                  by + BUBBLE_Y_PAD + LINE_H / 2.0F + line * LINE_H, MESSAGE_TEXT, false, Fx.TEXT);
            }
         }
         by += bubble.height() + BUBBLE_GAP;
      }
      Fx.unclip(g);
      if (bubbles.isEmpty()) {
         String state = this.model.status.startsWith("Loading") ? "Loading messages…" : "No messages yet";
         Fx.textCentered(g, state, x + w / 2.0F, (top + bottom) / 2.0F, 14, false, Fx.TEXT_SOFT);
      }

      int cy = this.composerY(c);
      int sx = ix + iw - SEND_W;
      int draftW = iw - SEND_W - CONTROL_GAP;
      boolean canSend = this.canSend();
      boolean sendHover = canSend && Fx.in(c.mx, c.my, sx, cy, SEND_W, FIELD_H);
      this.draft.draw(g, ix, cy, draftW, FIELD_H, "Message", Fx.in(c.mx, c.my, ix, cy, draftW, FIELD_H), 15);
      int fill = !canSend ? ClientUi.SURFACE_HI : sendHover ? ClientUi.ACCENT_HI : Fx.GREEN;
      Fx.round(g, sx, cy, SEND_W, FIELD_H, 6, fill);
      Fx.textCentered(g, "Send", sx + SEND_W / 2.0F, cy + FIELD_H / 2.0F, 14, true,
         canSend ? ClientUi.ON_ACCENT : Fx.TEXT_SOFT);

      int statusY = cy + FIELD_H + 10;
      if (!this.model.status.isEmpty() && !this.model.status.startsWith("Loading")) {
         Fx.text(g, Fx.fit(this.model.status, iw - 80, 12, false), ix, statusY, 12, false, Fx.TEXT_SOFT);
      }
      String text = this.draft.text();
      int length = text.codePointCount(0, text.length());
      if (length >= SocialModel.MESSAGE_LIMIT * 9 / 10) {
         Fx.textRightTabular(g, length + "/" + SocialModel.MESSAGE_LIMIT, ix + iw, statusY, 12, false, Fx.TEXT_SOFT);
      }
   }

   private int composerY(Fx.Canvas c) {
      return MenuShell.bodyY(c) + MenuShell.bodyH() - PAD - 20 - FIELD_H;
   }

   private void focus(FxField field) {
      this.query.focus(field == this.query);
      this.draft.focus(field == this.draft);
   }

   private boolean typing() {
      return this.query.focused() || this.draft.focused();
   }

   private boolean find() {
      if (!this.searching()) {
         return this.search();
      }

      this.model.clearSearch();
      this.query.set("");
      this.findNote = "";
      this.friendPage = 0;
      return true;
   }

   private boolean search() {
      if (this.query.text().trim().length() < 2) {
         this.findNote = "Type at least 2 characters";
         this.findNoteFor = this.query.text();
         return false;
      }

      if (!SocialModel.validSearch(this.query.text())) {
         this.findNote = "Use 2–16 letters, digits or _";
         this.findNoteFor = this.query.text();
         return false;
      }

      this.findNote = "";
      if (!this.model.search(this.query.text())) {
         return false;
      }

      this.friendPage = 0;
      return true;
   }

   private void openConversation(JsonObject entry) {
      String from = this.model.selected;
      if (this.model.select(entry)) {
         MenuShell.click();
         if (from != null) {
            if (this.draft.text().isEmpty()) {
               this.drafts.remove(from);
            } else {
               this.drafts.put(from, this.draft.text());
            }
         }

         String waiting = this.drafts.remove(this.model.selected);
         if (waiting != null || this.draftOwner != null) {
            this.draft.set(waiting == null ? "" : waiting);
         }

         this.draftOwner = this.model.selected;
         this.scroll.set(0.0F);
      }

      if (this.model.selected != null) {
         this.focus(this.draft);
         this.draft.caretToEnd();
      }
   }

   private void askRemoveFriend() {
      this.dialog = new FxDialog("Remove " + this.model.peerName + "?", "They are taken off your friends list and this conversation closes.")
         .button("Cancel", 0, null)
         .button("Remove friend", 3, this::removeFriend);
   }

   private void removeFriend() {
      if (this.model.selected != null) {
         JsonObject friend = new JsonObject();
         friend.addProperty("id", this.model.selected);
         this.model.respond(friend, "remove");
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (MenuShell.closing()) {
         return true;
      }

      if (event.button() != 1) {
         return true;
      }

      Motion.down(true);
      this.editorKeyArmed = false;
      Fx.Canvas c = Fx.canvas(event.x(), event.y());
      int mx = c.mx;
      int my = c.my;
      if (this.dialog != null) {
         this.dialog.click(c);
         return true;
      }

      if (MenuShell.navigationClick(c, mx, my, MenuShell.Page.FRIENDS, this)) {
         return true;
      }

      if (Fx.in(mx, my, this.closeX(c), this.closeY(c), CLOSE_SIZE, CLOSE_SIZE)) {
         MenuShell.click();
         MenuShell.closeToOrigin();
         return true;
      }

      int y = MenuShell.bodyY(c);
      int ix = contentX(c) + PAD;
      int iw = LEFT_W - 2 * PAD;
      int fieldWidth = iw - FIND_W - CONTROL_GAP;
      if (Fx.in(mx, my, ix, y + PAD, fieldWidth, FIELD_H)) {
         this.focus(this.query);
         this.query.caretToEnd();
         return true;
      }

      if (Fx.in(mx, my, ix + fieldWidth + CONTROL_GAP, y + PAD, FIND_W, FIELD_H)) {
         MenuShell.click();
         this.find();
         return true;
      }

      for (int i = 0; i < this.drawnFriends.size(); i++) {
         JsonObject entry = this.drawnFriends.get(i);
         int ry = this.rowY(c, i);
         if (Fx.in(mx, my, ix, ry, iw, ROW_H)) {
            if (this.drawnSearchResults) {
               if (this.model.invite(entry)) {
                  MenuShell.click();
               }
            } else if ("ACCEPTED".equals(SocialModel.text(entry, "status"))) {
               this.openConversation(entry);
            } else {
               boolean incoming = SocialModel.flag(entry, "incoming");
               if (mx >= ix + iw - DISMISS_W) {
                  if (this.model.respond(entry, incoming ? "decline" : "remove")) {
                     MenuShell.click();
                  }
               } else if (incoming && mx < ix + iw - DISMISS_W - CONTROL_GAP && this.model.respond(entry, "accept")) {
                  MenuShell.click();
               }
            }

            return true;
         }
      }

      int fy = this.pagerY(c);
      if (this.friendPages(c) > 1 && Fx.in(mx, my, ix, fy, PAGE_W, PAGE_H)) {
         if (this.friendPage > 0) {
            MenuShell.click();
            this.friendPage--;
         }

         return true;
      } else if (this.friendPages(c) > 1 && Fx.in(mx, my, ix + iw - PAGE_W, fy, PAGE_W, PAGE_H)) {
         if (this.friendPage + 1 < this.friendPages(c)) {
            MenuShell.click();
            this.friendPage++;
         }

         return true;
      } else {
         if (this.model.selected != null && Fx.in(mx, my, this.removeX(c), this.removeY(c), this.removeW(), REMOVE_H)) {
            MenuShell.click();
            this.askRemoveFriend();
            return true;
         }

         if (this.model.selected == null) {
            this.focus(null);
            return true;
         }
         if (this.model.older && Fx.in(mx, my, this.earlierX(c), this.removeY(c), EARLIER_W, REMOVE_H)) {
            if (this.model.older()) MenuShell.click();
            return true;
         }

         int rx = this.rightX(c) + PAD;
         int rw = this.rightW() - 2 * PAD;
         int cy = this.composerY(c);
         if (Fx.in(mx, my, rx, cy, rw - SEND_W - CONTROL_GAP, FIELD_H)) {
            this.focus(this.draft);
            this.draft.caretToEnd();
            return true;
         }

         if (Fx.in(mx, my, rx + rw - SEND_W, cy, SEND_W, FIELD_H)) {
            if (this.canSend()) {
               MenuShell.click();
            }

            this.send();
            return true;
         } else {
            this.focus(null);
            return true;
         }
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      Motion.down(false);
      return super.mouseReleased(event);
   }

   private void send() {
      if (this.canSend()) {
         this.model.send(this.draft.text());
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (vertical != 0.0 && !MenuShell.closing() && this.dialog == null) {
         Fx.Canvas c = Fx.canvas(mouseX, mouseY);
         if (c.mx >= this.rightX(c) && this.model.selected != null) {
            float max = this.maxScroll(c);
            if (vertical > 0.0 && this.scroll.target() >= max - 1.0F && this.model.older) {
               this.model.older();
            }

            this.scroll.wheel(-vertical, max);
         } else {
            for (this.pageWheel += vertical; this.pageWheel >= 1.0; this.pageWheel--) {
               this.friendPage = Math.max(0, this.friendPage - 1);
            }

            while (this.pageWheel <= -1.0) {
               this.friendPage = Math.min(this.friendPages(c) - 1, this.friendPage + 1);
               this.pageWheel++;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (MenuShell.closing()) {
         return true;
      }

      int key = event.key();
      if (this.dialog != null) {
         this.dialog.key(event);
         return true;
      }

      if (this.typing()) {
         FxField field = this.query.focused() ? this.query : this.draft;
         if (key == 41) {
            this.focus(null);
         } else if (key != 40 && key != 88) {
            if (key == 43) {
               this.focus(field == this.query ? this.draft : this.query);
            } else {
               field.key(event);
            }
         } else if (field == this.query) {
            this.search();
         } else if (event.hasShiftDown()) {
            this.draft.paste("\n");
         } else {
            this.send();
         }

         this.editorKeyArmed = false;
         return true;
      } else if (MenuShell.isEditorKey(key)) {
         if (MenuShell.heldEditorKey()) {
            return true;
         }

         this.editorKeyArmed = true;
         return true;
      } else {
         this.editorKeyArmed = false;
         if (key == 41) {
            MenuShell.closeToOrigin();
            return true;
         } else {
            return super.keyPressed(event);
         }
      }
   }

   public boolean keyReleased(KeyEvent event) {
      if (this.editorKeyArmed && MenuShell.isEditorKey(event.key())) {
         this.editorKeyArmed = false;
         if (!this.typing() && !MenuShell.closing()) {
            MenuShell.closeToGame();
         }

         return true;
      } else {
         return super.keyReleased(event);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      if (MenuShell.closing()) {
         return true;
      } else if (this.dialog != null) {
         this.dialog.typed(event.codepoint());
         return true;
      } else if (this.typing() && event.codepoint() >= 32) {
         this.editorKeyArmed = false;
         (this.query.focused() ? this.query : this.draft).typed(event.codepoint());
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   public void tick() {
      MenuShell.tick();
      this.model.tick();
      if (this.revision != this.model.revision) {
         this.revision = this.model.revision;
         if (this.tailVisible) {
            this.scroll.set(0.0F);
         }

         if (this.model.sessionExpired) {
            this.draft.set("");
            this.drafts.clear();
            this.scroll.set(0.0F);
         } else if (this.model.sentText != null) {
            if (this.model.sentTo != null && !this.model.sentTo.equals(this.model.selected)) {
               String kept = this.drafts.get(this.model.sentTo);
               if (kept != null && SocialModel.trimMessage(kept).equals(this.model.sentText)) {
                  this.drafts.remove(this.model.sentTo);
               }
            } else if (SocialModel.trimMessage(this.draft.text()).equals(this.model.sentText)) {
               this.draft.set("");
               this.scroll.set(0.0F);
            }
         }

         this.model.sentText = null;
      }

      if (!Objects.equals(this.draftOwner, this.model.selected)) {
         if (this.draftOwner != null && this.model.selected == null) {
            this.draft.set("");
         }

         this.draftOwner = this.model.selected;
      }

      this.model.view(this.tailVisible && Minecraft.getInstance().isWindowActive());
   }

   public void onClose() {
      MenuShell.closeToOrigin();
   }

   public void removed() {
      this.focus(null);
      Motion.down(false);
      if (this.dialog != null) {
         this.dialog.close();
         this.dialog = null;
      }

      this.model.close();
      this.workers.shutdown();
      super.removed();
   }

   public boolean isPauseScreen() {
      return MenuShell.pausesGame();
   }

   private record Bubble(List<String> lines, boolean outgoing, int width, int height) {
   }
}
