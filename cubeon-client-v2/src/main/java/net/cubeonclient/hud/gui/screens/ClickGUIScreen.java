package net.cubeonclient.hud.gui.screens;

import com.cubeon.client.ui.MenuLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.FxDialog;
import net.cubeonclient.hud.gui.FxField;
import net.cubeonclient.hud.gui.FxRows;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.Motion;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGUIScreen extends Screen implements MenuShell.MenuPage {
   private static ClickGUIScreen INSTANCE;
   private static Screen pendingOrigin;
   private static final int MODULE_H = MenuLayout.CARD_H;
   private static final int CARD_GAP = MenuLayout.CARD_GAP;
   private static final int COLUMNS = MenuLayout.MOD_COLUMNS;
   private final Motion.Scroll scroll = new Motion.Scroll();
   private final FxField search = new FxField(40).onChange(this::searchChanged);
   private boolean selectSearch;
   private boolean editorKeyArmed;
   private boolean openedByHeldKey;
   private boolean editorKeySilent;
   private FxDialog dialog;
   private static final Map<Module, CardKept> CARDS = new HashMap<>();
   private String searchHint;
   private int searchHintMods = -1;
   private List<Module> shown;
   private int shownMods = -1;
   private String shownText = "";

   public ClickGUIScreen() {
      super(Component.literal("Cubeon Client"));
      noteOrigin();
      INSTANCE = this;
   }

   public static ClickGUIScreen getInstance() {
      if (INSTANCE == null) {
         INSTANCE = new ClickGUIScreen();
      } else {
         noteOrigin();
      }

      return INSTANCE;
   }

   public static ClickGUIScreen openFresh() {
      return new ClickGUIScreen();
   }

   private static void noteOrigin() {
      Screen current = Minecraft.getInstance().gui.screen();
      if (!MenuShell.isMenu(current)) {
         pendingOrigin = current;
      }
   }

   public static void openFromEditor() {
      ClickGUIScreen menu = getInstance();
      pendingOrigin = null;
      Minecraft.getInstance().gui.setScreen(menu);
      MenuShell.openedOverDim(38);
   }

   public void added() {
      super.added();
      this.openedByHeldKey = !MenuShell.changingPage() && MenuShell.editorKeyDown();
      this.editorKeyArmed = false;
      this.selectSearch = true;
      MenuShell.added(pendingOrigin);
      pendingOrigin = null;
   }

   protected void init() {
      this.search.focus(true);
      if (!this.selectSearch) {
         this.search.caretToEnd();
      } else if (!this.search.text().isEmpty()) {
         this.search.selectAll();
      }

      this.selectSearch = false;
   }

   private ModuleManager manager() {
      return CubeOnClientMod.getInstance().getModuleManager();
   }

   private void searchChanged(String text) {
      this.scroll.set(0.0F);
   }

   private void clearSearch() {
      this.search.set("");
      this.scroll.set(0.0F);
   }

   private List<Module> shownModules() {
      String text = this.search.text();
      int mods = this.manager().getModules().size();
      if (this.shown != null && mods == this.shownMods && text.equals(this.shownText)) {
         return this.shown;
      }

      List<Module> out = new ArrayList<>();
      String query = text.toLowerCase(Locale.ROOT).trim();

      for (Module module : this.manager().getModules()) {
         if (query.isEmpty() || matches(module, query)) {
            out.add(module);
         }
      }

      this.shown = out;
      this.shownMods = mods;
      this.shownText = text;
      return out;
   }

   private static boolean matches(Module module, String query) {
      return module.getDisplayName().toLowerCase(Locale.ROOT).contains(query)
         || module.getName().toLowerCase(Locale.ROOT).contains(query)
         || module.getDescription() != null && module.getDescription().toLowerCase(Locale.ROOT).contains(query);
   }

   private static boolean stateOn(Module module) {
      return module.isHotkeyOnly() ? module.getKeyBinding() != 0 : module.isEnabled();
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      MenuShell.backdrop(graphics);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Fx.Canvas c = Fx.begin(g, mouseX, mouseY);
      MenuShell.dialogOpen(this.modal());
      MenuShell.drawFrame(g, c, MenuShell.Page.MODS);
      MenuShell.beginPage(g, c);
      MenuShell.beginRow(g, -1);
      this.drawTopBar(g, c);
      MenuShell.endRow(g);
      Module hovered = this.drawMods(g, c);
      MenuShell.endPage(g);
      MenuShell.tooltip(g, c, this.dialog == null ? hovered : null, hovered == null ? null : tip(hovered));
      if (this.dialog != null) {
         this.dialog.draw(g, c, MenuShell.panelX(c), MenuShell.panelY(c), MenuShell.PANEL_W, MenuShell.PANEL_H, 10);
         if (this.dialog.done()) {
            this.dialog = null;
         }
      }

      MenuShell.endFrame(g);
      Fx.end(g);
   }

   private static String tip(Module module) {
      String text = module.getDescription() == null ? "" : module.getDescription().trim();
      int code = KeybindManager.keyOf(module);
      if (code != 0) {
         String key = "Key: " + FxRows.KeyRow.keyName(code, KeybindManager.modifiersOf(module));
         text = text.isEmpty() ? key : text + (text.endsWith(".") ? " " : ". ") + key;
      }

      return text;
   }

   private boolean modal() {
      return this.dialog != null || MenuShell.closing();
   }

   private int closeX(Fx.Canvas c) {
      return MenuShell.contentX(c) + MenuShell.contentW() - 56;
   }

   private String actionLabel() {
      return "Reset";
   }

   private int actionX(Fx.Canvas c) {
      return this.closeX(c) - 12 - MenuShell.labelButtonW(this.actionLabel());
   }

   private int titleRight(Fx.Canvas c) {
      return this.actionX(c) - 12;
   }

   private int clearX(Fx.Canvas c) {
      return this.titleRight(c) - 38;
   }

   private String searchHint() {
      int mods = this.manager().getModules().size();
      if (mods != this.searchHintMods) {
         this.searchHintMods = mods;
         this.searchHint = "Search " + mods + " mods...";
      }

      return this.searchHint;
   }

   private void drawTopBar(GuiGraphicsExtractor g, Fx.Canvas c) {
      int x = MenuShell.contentX(c);
      int y = MenuShell.barY(c);
      int titleRight = this.titleRight(c);
      String action = this.actionLabel();
      int after = MenuShell.drawTitle(g, x, y, titleRight - x, null, "Mods", null);
      Fx.icon(g, "\uef7a", after + 10, y + 28.0F, 22.0F, -6052957);
      int tx = after + 32;
      boolean has = !this.search.text().isEmpty();
      this.search.drawText(g, tx, y, titleRight - tx - (has ? 48 : 24), 56, this.searchHint(), 16.0F, -1);
      if (has) {
         int cx = this.clearX(c);
         boolean over = !this.modal() && Fx.in(c.mx, c.my, cx, y + 13, 30, 30);
         MenuShell.lift(g, cx, y + 13, 30, 30, 8, "mods-search-clear", over);
         Fx.icon(g, "\ue5cd", cx + 15, y + 28.0F, 16.0F, over ? -1 : -6643544);
      }
      MenuShell.drawLabelButton(g, c, this.actionX(c), y, action);

      MenuShell.drawIconButton(g, c, this.closeX(c), y, "\ue5cd");
   }

   private static int gridY(Fx.Canvas c) {
      return MenuShell.listY(c);
   }

   private static int gridH() {
      return MenuShell.listH();
   }

   private static boolean onGear(int mx, int my, int x, int y) {
      return Fx.in(mx, my, x + cardW() - 52, y, 52, MODULE_H);
   }

   private static int cardW() {
      return MenuLayout.CARD_W;
   }

   private int cardX(Fx.Canvas c, int index) {
      return MenuShell.contentX(c) + index % COLUMNS * (cardW() + CARD_GAP);
   }

   private int cardY(Fx.Canvas c, int index) {
      return gridY(c) + index / COLUMNS * (MODULE_H + CARD_GAP);
   }

   private float maxScroll(int cards) {
      int rows = (cards + COLUMNS - 1) / COLUMNS;
      int total = rows * MODULE_H + Math.max(0, rows - 1) * CARD_GAP;
      return Math.max(0, total - gridH());
   }

   private int listMouseY(Fx.Canvas c) {
      return c.my + Math.round(this.scroll.value());
   }

   private int visibleRow(Fx.Canvas c, int cardTop) {
      return Math.round((cardTop - this.scroll.value() - gridY(c)) / (MODULE_H + CARD_GAP));
   }

   private void drawCardBase(GuiGraphicsExtractor g, int x, int y, float lit, boolean hover, Object key) {
      float t = Fx.anim(key, hover, 120);
      int fill = Fx.mix(0xDF131711, 0xE8283A23, Math.max(t, lit * 0.72F));
      int border = Fx.mix(Fx.mix(Fx.TITLE_LINE, Fx.TITLE_LINE_HOT, t), Fx.GREEN, lit * 0.68F);
      if (hover && Motion.down()) {
         fill = Fx.mix(fill, 0xE80A0D0B, 0.4F);
      }
      Fx.flat(g, x, y, cardW(), MODULE_H, 8, fill, border);
   }

   private Module drawMods(GuiGraphicsExtractor g, Fx.Canvas c) {
      List<Module> modules = this.shownModules();
      float max = maxScroll(modules.size());
      float scrolled = this.scroll.update(max);
      int bodyX = MenuShell.contentX(c);
      int bodyY = gridY(c);
      int bodyH = gridH();
      if (modules.isEmpty()) {
         this.drawNoResults(g, c);
         return null;
      }

      Module under = null;
      Fx.clip(g, bodyX, bodyY, MenuShell.contentW(), bodyH);
      Fx.scrollBegin(g, scrolled);
      boolean mouseInBody = !this.modal() && !this.scroll.dragging() && Fx.in(c.mx, c.my, bodyX, bodyY, MenuShell.contentW(), bodyH);
      int my = this.listMouseY(c);

      for (int i = 0; i < modules.size(); i++) {
         int x = this.cardX(c, i);
         int y = this.cardY(c, i);
         if (y + MODULE_H - scrolled < bodyY || y - scrolled > bodyY + bodyH) {
            continue;
         }

         Module module = modules.get(i);
         boolean hover = mouseInBody && Fx.in(c.mx, my, x, y, cardW(), MODULE_H);
         if (hover) {
            under = module;
         }
         MenuShell.beginRow(g, this.visibleRow(c, y));
         this.drawCard(g, c, module, x, y, my, hover);
         MenuShell.endRow(g);
      }

      Fx.scrollEnd(g);
      Fx.unclip(g);
      this.scroll.drawBar(g, MenuShell.scrollbarX(c), bodyY, bodyH, max, c.mx, c.my);
      return under;
   }

   private void drawCard(GuiGraphicsExtractor g, Fx.Canvas c, Module module, int x, int y, int my, boolean hover) {
      int w = cardW();
      float mid = y + MODULE_H / 2.0F;
      boolean on = stateOn(module);
      float lit = Fx.anim(module, on, 160);
      CardKept kept = CARDS.computeIfAbsent(module, CardKept::new);
      this.drawCardBase(g, x, y, lit, hover, kept.card);
      Fx.image(g, CubeOnUI.icon(module), x + 16, Math.round(mid) - 19, 38, 38,
         Fx.alpha(Fx.WHITE, Math.round(180 + 75 * lit)));
      int key = KeybindManager.keyOf(module);
      String name = kept.name.fit(module.getDisplayName(), w - 178, 18, true);
      Fx.text(g, name, x + 66, key == 0 ? mid : mid - 10, 18, true, Fx.TEXT);
      if (key != 0) {
         String cap = kept.cap.fit(FxRows.KeyRow.keyName(key, KeybindManager.modifiersOf(module)), w - 178, 13, false);
         Fx.text(g, cap, x + 66, mid + 12, 13, false, Fx.MUTED);
      }
      boolean gear = hover && onGear(c.mx, my, x, y);
      MenuShell.drawChipButton(g, x + w - 48, Math.round(mid) - 18, 36, Fx.Icons.SETTINGS, gear, kept.gear);
      if (!module.isHotkeyOnly()) {
         Fx.toggle(g, x + w - 108, Math.round(mid) - 13, on, hover && !gear, kept.switchKey);
      }
   }

   private int clearW() {
      return Fx.textW("Clear search", 15.0F, false) + 48;
   }

   private void drawNoResults(GuiGraphicsExtractor g, Fx.Canvas c) {
      float cx = MenuShell.contentX(c) + MenuShell.contentW() / 2.0F;
      int mid = gridY(c) + gridH() / 2;
      MenuShell.beginRow(g, 0);
      String query = Fx.fit(this.search.text().trim(), 360, 17.0F, false);
      if (query.isEmpty()) {
         Fx.textCentered(g, "No mods here", cx, mid, 16.0F, false, -6643544);
         MenuShell.endRow(g);
      } else {
         Fx.textCentered(g, "No mods called “" + query + "”", cx, mid - 30, 17.0F, false, -2236963);
         Fx.textCentered(g, "Check the spelling, or look through the list.", cx, mid - 4, 14.0F, false, -6643544);
         int bw = this.clearW();
         int bx = Math.round(cx - bw / 2.0F);
         boolean hover = !this.modal() && Fx.in(c.mx, c.my, bx, mid + 20, bw, 44);
         float t = MenuShell.barLook(g, bx, mid + 20, bw, 44, 14, "mods-clear-search", hover);
         Fx.textCentered(g, "Clear search", cx, mid + 42, 15.0F, false, Fx.mix(-2236963, -1, t));
         MenuShell.endRow(g);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (MenuShell.closing()) {
         return true;
      }

      Fx.Canvas c = Fx.canvas(event.x(), event.y());
      int mx = c.mx;
      int my = c.my;
      int button = event.button();
      if (button == 1) {
         Motion.down(true);
      }

      this.editorKeyArmed = false;
      if (this.dialog != null) {
         if (button == 1) {
            this.dialog.click(c);
         }

         return true;
      } else {
         if (button != 1) {
            return true;
         }

         if (MenuShell.navigationClick(c, mx, my, MenuShell.Page.MODS, this)) {
            return true;
         }

         int barY = MenuShell.barY(c);
         if (Fx.in(mx, my, this.closeX(c), barY, 56, 56)) {
            MenuShell.click();
            MenuShell.closeToOrigin();
            return true;
         }

         String action = this.actionLabel();
         if (action != null && Fx.in(mx, my, this.actionX(c), barY, MenuShell.labelButtonW(action), 56)) {
            MenuShell.click();
            this.askReset();
            return true;
         }

         if (!Fx.in(mx, my, MenuShell.contentX(c), barY, this.titleRight(c) - MenuShell.contentX(c), 56)) {
            int bodyY = gridY(c);
            int cards = this.shownModules().size();
            if (this.scroll.pressBar(mx, my, MenuShell.scrollbarX(c), bodyY, gridH(), maxScroll(cards))) {
               return true;
            }

            if (!Fx.in(mx, my, MenuShell.contentX(c), bodyY, MenuShell.contentW(), gridH())) {
               return true;
            }

            List<Module> modules = this.shownModules();
            if (modules.isEmpty()) {
               int bw = this.clearW();
               int mid = bodyY + gridH() / 2;
               if (!this.search.text().isEmpty() && Fx.in(mx, my, MenuShell.contentX(c) + (MenuShell.contentW() - bw) / 2, mid + 20, bw, 44)) {
                  MenuShell.click();
                  this.clearSearch();
               }

               return true;
            } else {
               int lmy = this.listMouseY(c);
               int w = cardW();

               for (int i = 0; i < modules.size(); i++) {
                  int x = this.cardX(c, i);
                  int y = this.cardY(c, i);
                  if (Fx.in(mx, lmy, x, y, w, MODULE_H)) {
                     Module module = modules.get(i);
                     boolean gear = onGear(mx, lmy, x, y);
                     MenuShell.click();
                     if (!gear && !module.isHotkeyOnly()) {
                        this.manager().toggleModule(module);
                        if (!this.search.text().isEmpty()) {
                           this.search.focus(true);
                           this.search.selectAll();
                        }
                     } else {
                        // Return to the card as clicked, even during a wheel glide.
                        this.scroll.set(this.scroll.value());
                        MenuShell.go(new ModuleConfigScreen(module, this));
                     }

                     return true;
                  }
               }

               return true;
            }
         } else if (!this.search.text().isEmpty() && mx >= this.clearX(c)) {
            MenuShell.click();
            this.clearSearch();
            return true;
         } else {
            this.search.focus(true);
            this.search.caretToEnd();
            return true;
         }
      }
   }

   private void askReset() {
      this.dialog = new FxDialog(
            "Reset mods?",
            "“Turn everything off” only switches every mod off: keys, settings and HUD positions stay. “Back to defaults” also puts every mod's settings, keys and HUD positions back to how they came. Neither can be undone."
         )
         .button("Cancel", 0, null)
         .button("Turn everything off", 1, () -> {
            this.manager().resetAllRemoved();
         })
         .button("Back to defaults", 3, () -> {
            this.manager().resetToDefaults();
         });
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.scroll.dragging()) {
         Fx.Canvas c = Fx.canvas(event.x(), event.y());
         int cards = this.shownModules().size();
         this.scroll.dragBar(c.my, gridY(c), gridH(), maxScroll(cards));
         return true;
      } else {
         return super.mouseDragged(event, deltaX, deltaY);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      Motion.down(false);
      this.scroll.release();
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (this.modal()) {
         return true;
      }

      Fx.Canvas c = Fx.canvas(mouseX, mouseY);
      if (Fx.in(c.mx, c.my, MenuShell.contentX(c), gridY(c), MenuShell.contentW(), gridH())) {
         this.scroll.wheel(vertical, maxScroll(this.shownModules().size()));
      }

      return true;
   }

   private static boolean modifierKey(int key) {
      return key == 225 || key == 229 || key == 224 || key == 228 || key == 226 || key == 230;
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

      if (!MenuShell.isEditorKey(key)) {
         this.editorKeyArmed = false;
         if (key == 41) {
            if (!this.search.text().isEmpty()) {
               this.clearSearch();
            } else {
               MenuShell.closeToOrigin();
            }

            return true;
         } else {
            return this.search.key(event) ? true : super.keyPressed(event);
         }
      } else if (!this.openedByHeldKey && !MenuShell.heldEditorKey()) {
         this.editorKeyArmed = true;
         this.editorKeySilent = !modifierKey(key) && this.search.text().isEmpty();
         return true;
      } else {
         return true;
      }
   }

   public boolean keyReleased(KeyEvent event) {
      if (this.openedByHeldKey && MenuShell.isEditorKey(event.key())) {
         this.openedByHeldKey = false;
         return true;
      }

      if (this.editorKeyArmed && MenuShell.isEditorKey(event.key())) {
         this.editorKeyArmed = false;
         if (this.dialog == null && !MenuShell.closing()) {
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
      }

      if (this.dialog != null) {
         this.dialog.typed(event.codepoint());
         return true;
      }

      if (event.codepoint() >= 32) {
         if (this.openedByHeldKey && !modifierKey(MenuShell.editorKeyCode())) {
            return true;
         }

         if (this.editorKeyArmed && this.editorKeySilent) {
            return true;
         }

         this.editorKeyArmed = false;
         if (!this.search.focused()) {
            this.search.focus(true);
         }

         this.search.typed(event.codepoint());
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   public void tick() {
      MenuShell.tick();
   }

   public boolean isPauseScreen() {
      return MenuShell.pausesGame();
   }

   public void removed() {
      this.search.focus(false);
      Motion.down(false);
      if (this.dialog != null) {
         this.dialog.close();
         this.dialog = null;
      }

      if (!MenuShell.changingPage()) {
         this.manager().flushSave();
      }

      super.removed();
   }

   public void onClose() {
      MenuShell.closeToOrigin();
   }

   private static final class CardKept {
      final String card;
      final String gear;
      final String switchKey;
      final Fx.Kept name = new Fx.Kept();
      final Fx.Kept cap = new Fx.Kept();

      CardKept(Module module) {
         this.card = module.getName() + "#card";
         this.gear = module.getName() + "#gear";
         this.switchKey = module.getName() + "#switch";
      }
   }
}
