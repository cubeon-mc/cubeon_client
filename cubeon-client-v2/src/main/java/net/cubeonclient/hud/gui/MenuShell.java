package net.cubeonclient.hud.gui;

import com.cubeon.client.ui.MenuLayout;
import com.cubeon.client.hud.screen.SkinLibraryScreen;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.cubeonclient.hud.core.ClientSettings;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.screens.ClickGUIScreen;
import net.cubeonclient.hud.gui.screens.HudOverlayScreen;
import net.cubeonclient.hud.gui.screens.ModuleConfigScreen;
import net.cubeonclient.hud.gui.screens.SocialsScreen;
import net.cubeonclient.hud.gui.screens.WaypointsScreen;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.cubeonclient.hud.launcher.OptionalMenuIntegrations;
import net.cubeonclient.hud.launcher.TitleBackdrop;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.render.MenuBlur;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class MenuShell {
   public static final int PANEL_W = MenuLayout.PANEL_W;
   public static final int PANEL_H = MenuLayout.PANEL_H;
   private static final int NAV_H = MenuLayout.NAV_H;
   public static final int PAD = MenuLayout.PAD;
   public static final int BAR_H = MenuLayout.BAR_H;
   public static final int GAP = 12;
   public static final int ROW_BAR = -1;
   public static final int ROW_FRAME = -2;
   public static final int DANGER_LINE = -42419;
   public static final int DANGER_TEXT = -30080;
   public static final int FAINT = -6643544;
   public static final int PANEL_RADIUS = 20;
   private static Screen origin;
   private static boolean internal;
   private static long openStart;
   private static long closeStart;
   private static Screen closeTarget;
   private static int closeDim = -1;
   private static int openDim;
   private static long wentAt;
   private static final long ARRIVAL_NANOS = 300000000L;
   private static boolean keyHeldAtArrival;
   private static float closeFrom = 1.0F;
   private static float closeSizeScale = 1.0F;
   private static float closeFadeScale = 1.0F;
   private static float closeAlphaFix;
   private static boolean dialogOpen;
   private static boolean finishQueued;
   private static boolean blurBroken;
   private static boolean blurRecipeBroken;
   private static boolean pictureWarmed;
   private static List<Identifier> ahead = List.of();
   private static int aheadNext;
   private static final int AHEAD_PER_FRAME = 6;
   private static final int CARD_ICON = 69;
   private static final int KEY_CAP_RADIUS = 6;
   private static final int BAR_RADIUS = 14;
   private static boolean lettersAsked;
   private static boolean previewAsked;
   private static final float[] LETTERS_REGULAR = new float[]{11.0F, 12.0F, 13.0F, 14.0F, 15.0F, 16.0F, 17.0F};
   private static final float[] LETTERS_BOLD = new float[]{15.0F, 16.0F, 20.0F, 22.0F};
   private static final long LETTERS_BUDGET_NANOS = 1000000L;
   private static long pageStart;
   private static boolean pageWhole;
   private static long frameRowStart;
   private static float frameFade = 1.0F;
   private static long resultsStart;
   public static final int CATS_H = 56;
   public static final int LIST_GAP = MenuLayout.LIST_GAP;
   private static final int OPEN_MS = 300;
   private static final int CLOSE_MS = 170;
   private static final float POP_IN = 0.955F;
   private static final float FADE_SHARE = 0.4F;
   private static int framesOpen;
   private static final float PICTURE_SHARE = 0.1309035F;
   public static final int WINDOW_OPEN_MS = 300;
   public static final int RAIL_BOX_W = 96;
   public static final int RAIL_TOP = 92;
   public static final int RAIL_BOTTOM = 770;
   private static final int ENTRY_OFF = Fx.DIM;
   private static String modsText = "";
   private static int modsTextFor = -1;
   private static final int HOVER_LINE = Fx.PLATE_LINE_HOT;
   private static final Map<Object, MenuShell.HoverOf> HOVERS = new HashMap<>();
   private static final long TIP_DELAY = 400000000L;
   private static Object tipKey;
   private static long tipSince;
   private static int tipMx;
   private static int tipMy;
   private static boolean tipUp;
   private static List<String> tipLines = List.of();
   private static int tipX;
   private static int tipY;

   private MenuShell() {
   }

   public static boolean isMenu(Screen screen) {
      return screen instanceof MenuShell.MenuPage;
   }

   private static float openShown() {
      return Motion.since(openStart, 300);
   }

   public static void opened(Screen from) {
      origin = isMenu(from) ? null : from;
      openDim = Math.max(0, dimOf(from));
      openStart = Fx.nowNanos();
      framesOpen = 0;
      OpenWatch.opened();
      closeStart = 0L;
      closeTarget = null;
      pageStart = 0L;
      frameRowStart = 0L;
      tipKey = null;
   }

   public static void openedOverDim(int alpha) {
      openDim = Math.max(0, alpha);
   }

   public static boolean pausesGame() {
      return origin instanceof PauseScreen;
   }

   public static boolean changingPage() {
      return internal;
   }

   public static boolean justArrived() {
      return wentAt != 0L && System.nanoTime() - wentAt < 300000000L;
   }

   public static boolean heldEditorKey() {
      return keyHeldAtArrival;
   }

   public static void added(Screen from) {
      if (!internal) {
         opened(from);
      }

      closeStart = 0L;
      keyHeldAtArrival = editorKeyDown();
   }

   public static void go(Screen next) {
      if (next != null && !closing()) {
         wentAt = System.nanoTime();
         internal = true;

         try {
            pageChanged(true);
            frameRowStart = pageStart;
            OpenWatch.opened();
            Minecraft.getInstance().gui.setScreen(next);
         } finally {
            internal = false;
         }
      }
   }

   public static Screen origin() {
      Minecraft mc = Minecraft.getInstance();
      return origin instanceof HudOverlayScreen && mc.level == null ? null : origin;
   }

   public static void closeTo(Screen target) {
      if (!closing()) {
         closeTarget = target;
         closeDim = dimOf(target);
         float shown = openShown();
         float from = 1.0F;
         closeSizeScale = 1.0F;
         closeFadeScale = 1.0F;
         closeAlphaFix = 0.0F;
         if (shown < 1.0F) {
            from = Math.max(0.001F, (float)Math.sqrt(openSolid(shown)));
            float grown = closeSize(from) - 0.955F;
            closeSizeScale = grown > 1.0E-6F ? (openSize(shown) - 0.955F) / grown : 0.0F;
            float fade = smoother(shown);
            float closing = smoother(from);
            closeFadeScale = closing > 1.0E-6F ? Math.min(1.0F, fade / closing) : 0.0F;
            closeAlphaFix = dimAlpha(fade, openDim) - dimAlpha(fade, closeDim);
         }

         closeFrom = from;
         closeStart = Fx.nowNanos() - Math.round((1.0F - from) * 170.0F * 1000000.0);
         tipKey = null;
      }
   }

   private static float closeFixShare(float shown) {
      return closeFrom <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, shown / closeFrom));
   }

   private static float smoother(float t) {
      float s = Math.max(0.0F, Math.min(1.0F, t));
      return s * s * s * (s * (s * 6.0F - 15.0F) + 10.0F);
   }

   private static float openSolid(float shown) {
      float solid = Math.max(0.0F, Math.min(1.0F, shown / 0.4F));
      return solid * solid * (3.0F - 2.0F * solid);
   }

   private static float openSize(float shown) {
      return 0.955F + 0.045000017F * Motion.out(shown);
   }

   private static float closeSize(float shown) {
      float t = Math.max(0.0F, Math.min(1.0F, shown));
      return 1.0F - 0.045000017F * (1.0F - t * t * t);
   }

   private static float closeFade(float shown) {
      return Math.max(0.0F, Math.min(1.0F, smoother(shown) * closeFadeScale));
   }

   private static float closingSize(float shown) {
      return Math.max(0.5F, Math.min(1.0F, 0.955F + (closeSize(shown) - 0.955F) * closeSizeScale));
   }

   public static void leaveNow(Screen target) {
      if (!closing()) {
         closeTarget = target;
         tipKey = null;
         finishClose();
      }
   }

   public static void closeToOrigin() {
      closeTo(origin());
   }

   public static void closeToGame() {
      closeTo(null);
   }

   public static boolean closing() {
      return closeStart != 0L;
   }

   public static void dialogOpen(boolean open) {
      dialogOpen = open;
   }

   public static void tick() {
      if (closeStart != 0L && !(Motion.since(closeStart, 170) < 1.0F)) {
         finishClose();
      }
   }

   private static void queueFinish() {
      if (!finishQueued) {
         finishQueued = true;
         Minecraft mc = Minecraft.getInstance();

         try {
            mc.schedule(() -> {
               finishQueued = false;
               if (closeStart != 0L && Motion.since(closeStart, 170) >= 1.0F && isMenu(mc.gui.screen())) {
                  finishClose();
               }
            });
         } catch (RuntimeException notNow) {
            finishQueued = false;
         }
      }
   }

   private static void finishClose() {
      Screen target = closeTarget;
      closeTarget = null;
      Minecraft.getInstance().gui.setScreen(target);
      closeStart = 0L;
      if (target instanceof HudOverlayScreen editor) {
         editor.enterFromMenu();
      } else if (target instanceof PauseScreen) {
         LauncherRenderer.pauseReturned();
      }

      FxField.releaseAll();
   }

   public static boolean editorKeyDown() {
      try {
         KeybindManager keys = KeybindManager.getInstance();
         KeyMapping[] shortcuts = keys == null ? null : keys.clientShortcuts();
         int code = shortcuts != null && shortcuts.length != 0 ? KeybindManager.codeOf(shortcuts[0]) : 0;
         return code > 0 && GameplayInput.isHeld(code);
      } catch (RuntimeException e) {
         return false;
      }
   }

   public static int editorKeyCode() {
      try {
         Key bound = KeyMappingHelper.getBoundKeyOf(KeybindManager.getInstance().clientShortcuts()[0]);
         return bound.getType() == Type.MOUSE ? 0 : Math.max(0, bound.getValue());
      } catch (RuntimeException e) {
         return 0;
      }
   }

   public static boolean isEditorKey(int key) {
      try {
         Key bound = KeyMappingHelper.getBoundKeyOf(KeybindManager.getInstance().clientShortcuts()[0]);
         return bound.getType() == Type.MOUSE ? false : bound.getValue() > 0 && bound.getValue() == key;
      } catch (RuntimeException e) {
         return key == 229;
      }
   }

   public static String editorKeyName() {
      try {
         return KeyMappingHelper.getBoundKeyOf(KeybindManager.getInstance().clientShortcuts()[0]).getDisplayName().getString();
      } catch (RuntimeException e) {
         return "Right Shift";
      }
   }

   public static void click() {
      if (ClientPreferences.flag("menu_sounds", true)) {
         try {
            AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
         } catch (RuntimeException var1) {
         }
      }
   }

   public static void backdrop(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      TitleBackdrop.renderBehindMenu(g);
      if (!blurBroken && mc.level != null && ClientPreferences.flag("menu_blur", true)) {
         try {
            if (mc.options.getMenuBackgroundBlurriness() >= 1) {
               g.blurBeforeThisStratum();
            }
         } catch (RuntimeException e) {
            blurBroken = true;
         }
      }
   }

   public static float blurShare() {
      Screen screen = Minecraft.getInstance().gui.screen();
      if (screen instanceof WaypointsScreen waypoints) {
         return waypoints.shown();
      } else if (!isMenu(screen)) {
         return 1.0F;
      } else {
         return closeStart != 0L ? closeFade(1.0F - Motion.since(closeStart, 170)) : smoother(openShown());
      }
   }

   public static float shown() {
      return closeStart != 0L ? 1.0F - Motion.since(closeStart, 170) : openShown();
   }

   public static float solid() {
      return frameFade;
   }

   public static Identifier blurRecipe() {
      Screen screen = Minecraft.getInstance().gui.screen();
      return !blurRecipeBroken && (isMenu(screen) || screen instanceof WaypointsScreen) ? MenuBlur.RECIPE : null;
   }

   public static void warm() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.isGameLoadFinished()) {
         Screen screen = mc.gui.screen();
         if (!isMenu(screen)) {
            PicturesAhead.finish();
            if (!pictureWarmed && mc.gui.overlay() == null) {
               pictureWarmed = true;
               if (ClientPreferences.flag("menu_background", true)) {
                  PicturesAhead.request(Fx.VERSION_ART);
               }

               listAhead();
            }

            readAhead(mc);
            if (pictureWarmed && ahead.isEmpty() && PicturesAhead.idle()) {
               lettersAhead();
            }

            if (mc.level != null) {
               if (!previewAsked) {
                  previewAsked = true;
                  PicturesAhead.request(Fx.VERSION_ART);
               }

               if (ClientPreferences.flag("menu_blur", true)) {
                  MenuBlur.warm();
               }
            }
         }
      }
   }

   private static void lettersAhead() {
      if (FxText.ready()) {
         if (!lettersAsked) {
            lettersAsked = true;

            try {
               int[] regular = Fx.menuTextPixels(LETTERS_REGULAR);
               int[] bold = Fx.menuTextPixels(LETTERS_BOLD);
               int[] sizes = new int[regular.length + bold.length];
               boolean[] heavy = new boolean[sizes.length];
               System.arraycopy(regular, 0, sizes, 0, regular.length);
               System.arraycopy(bold, 0, sizes, regular.length, bold.length);
               Arrays.fill(heavy, regular.length, heavy.length, true);
               FxText.makeAhead(sizes, heavy);
            } catch (RuntimeException unknown) {
               return;
            }
         }

         FxText.makeSomeAhead(1000000L);
      }
   }

   private static void listAhead() {
      Set<Identifier> list = new LinkedHashSet<>();

      try {
         List<Identifier> icons = new ArrayList<>();
         ModuleManager manager = ModuleManager.getInstance();
         if (manager != null) {
            for (Module module : manager.getModules()) {
               icons.add(CubeOnUI.icon(module));
            }
         }

         Fx.menuSizes((g, c) -> {
            int px = panelX(c);
            int py = panelY(c);
            list.add(Fx.shadowPicture(20));
            list.add(Fx.imagePicture(g, Fx.CUBEON_MARK, px + 38, py + 22 + 6, 43, 44));
            list.addAll(Fx.edgePictures());
            for (Identifier icon : icons) {
               Fx.iconPictures(g, icon, 38, list);
            }
         });
      } catch (RuntimeException var6) {
      }

      list.remove(null);

      try {
         ResourceManager files = Minecraft.getInstance().getResourceManager();
         list.removeIf(picture -> files.getResource(picture).isEmpty());
      } catch (RuntimeException unknown) {
         list.clear();
      }

      ahead = new ArrayList<>(list);
      aheadNext = 0;
   }

   private static void readAhead(Minecraft mc) {
      if (aheadNext < ahead.size() && !isMenu(mc.gui.screen())) {
         for (int n = 0; n < 6 && aheadNext < ahead.size(); n++) {
            PicturesAhead.request(ahead.get(aheadNext++));
         }

         if (aheadNext >= ahead.size()) {
            ahead = List.of();
            aheadNext = 0;
         }
      }
   }

   public static boolean blurRecipeWorks() {
      return !blurRecipeBroken;
   }

   public static void blurRecipeFailed() {
      blurRecipeBroken = true;
   }

   private static void dim(GuiGraphicsExtractor g, Fx.Canvas c, float shown, float closeShown) {
      if (closeStart == 0L) {
         drawWindowDim(g, c, shown, openDim);
      } else {
         int alpha = Math.round(dimAlpha(shown, closeDim) + closeAlphaFix * closeFixShare(closeShown));
         alpha = Math.max(0, Math.min(255, alpha));
         if (alpha > 0) {
            Fx.rect(g, 0, 0, c.w + 1, c.h + 1, Fx.alpha(-16184820, alpha));
         }
      }
   }

   private static float dimAlpha(float shown, int other) {
      double percent = ClientPreferences.number("menu_dim", 40.0, 0.0, 80.0);
      int own = (int)Math.round(255.0 * percent / 100.0);
      return other >= 0 ? other + (own - other) * shown : own;
   }

   public static int dimOf(Screen screen) {
      if (screen == null || screen instanceof TitleScreen) {
         return 0;
      } else if (screen instanceof HudOverlayScreen) {
         return 38;
      } else {
         return screen instanceof PauseScreen ? 166 : -1;
      }
   }

   public static void drawWindowDim(GuiGraphicsExtractor g, Fx.Canvas c, float shown, int other) {
      int alpha = Math.round(dimAlpha(shown, other));
      if (alpha > 0) {
         Fx.rect(g, 0, 0, c.w + 1, c.h + 1, Fx.alpha(-16184820, alpha));
      }
   }

   public static void pageChanged(boolean whole) {
      pageStart = Fx.nowNanos();
      pageWhole = whole;
   }

   public static void beginPage(GuiGraphicsExtractor g, Fx.Canvas c) {
      beginPage(g, c, true);
   }

   public static void beginPage(GuiGraphicsExtractor g, Fx.Canvas c, boolean rail) {
      Fx.clip(g, panelX(c) + 1, panelY(c) + 1, PANEL_W - 2, PANEL_H - 2);
   }

   public static void endPage(GuiGraphicsExtractor g) {
      Fx.unclip(g);
   }

   public static float rowProgress(int row) {
      if (row == -2) {
         if (frameRowStart == 0L) {
            return 1.0F;
         }

         float t = (float)(Fx.nowNanos() - frameRowStart) / 1000000.0F / 220.0F;
         return t >= 1.0F ? 1.0F : (t <= 0.0F ? 0.0F : Motion.out(t));
      } else {
         if (pageStart == 0L) {
            return 1.0F;
         }

         if (row == -1 && !pageWhole) {
            return 1.0F;
         }

         float delay = row == -1 ? 0.0F : Math.min(Math.max(row, 0), 3) * 10.0F;
         float t = ((float)(Fx.nowNanos() - pageStart) / 1000000.0F - delay) / 220.0F;
         return t >= 1.0F ? 1.0F : (t <= 0.0F ? 0.0F : Motion.out(t));
      }
   }

   public static void resultsChanged() {
      resultsStart = Fx.nowNanos();
   }

   public static void beginRow(GuiGraphicsExtractor g, int row) {
      float e = rowProgress(row);
      Motion.shift(g, 0.0F, 12.0F * (1.0F - e));
      float alpha = row != -1 && row != -2 ? e * Motion.since(resultsStart, 100) : e;
      if (alpha < 1.0F) {
         HudStack.setFade(frameFade * alpha);
      }
   }

   public static void beginAppear(GuiGraphicsExtractor g, float progress) {
      float e = Math.max(0.0F, Math.min(1.0F, progress));
      Motion.shift(g, 0.0F, 12.0F * (1.0F - e));
      if (e < 1.0F) {
         HudStack.setFade(frameFade * e);
      }
   }

   public static void beginShow(GuiGraphicsExtractor g, float progress) {
      float e = Math.max(0.0F, Math.min(1.0F, progress));
      Motion.shift(g, 0.0F, 0.0F);
      if (e < 1.0F) {
         HudStack.setFade(frameFade * e);
      }
   }

   public static void endRow(GuiGraphicsExtractor g) {
      Motion.unshift(g);
      HudStack.setFade(frameFade);
   }

   public static int panelX(Fx.Canvas c) {
      return (c.w - PANEL_W) / 2;
   }

   public static int panelY(Fx.Canvas c) {
      return (c.h - PANEL_H) / 2;
   }

   public static int contentX(Fx.Canvas c) {
      return panelX(c) + PAD;
   }

   public static int contentW() {
      return PANEL_W - 2 * PAD;
   }

   public static int barY(Fx.Canvas c) {
      return panelY(c) + 22;
   }

   public static int bodyY(Fx.Canvas c) {
      return barY(c) + 56 + 22;
   }

   public static int bodyH() {
      return PANEL_H - BAR_H - NAV_H - 4 * PAD;
   }

   public static int scrollbarX(Fx.Canvas c) {
      return panelX(c) + PANEL_W - 13;
   }

   public static int listY(Fx.Canvas c) {
      return barY(c) + 56 + 14;
   }

   public static int listH() {
      return PANEL_H - BAR_H - NAV_H - 3 * PAD - LIST_GAP;
   }

   public static void endFrame(GuiGraphicsExtractor g) {
      Fx.popEnd();
      HudStack.endFade();
      frameFade = 1.0F;
      dialogOpen = false;
   }

   public static void drawFrame(GuiGraphicsExtractor g, Fx.Canvas c, MenuShell.Page active) {
      drawFrame(g, c, active, true);
   }

   public static void drawFrame(GuiGraphicsExtractor g, Fx.Canvas c, MenuShell.Page active, boolean rail) {
      long now = Fx.nowNanos();
      if (keyHeldAtArrival && !editorKeyDown()) {
         keyHeldAtArrival = false;
      }

      if (closeStart == 0L && framesOpen == 0) {
         openStart = now;
         framesOpen = 1;
      }

      Screen showing = Minecraft.getInstance().gui.screen();
      OpenWatch.frame(showing == null ? "Menu" : showing.getClass().getSimpleName());
      boolean leaving = closeStart != 0L;
      float shown = leaving ? 1.0F - Motion.since(closeStart, 170) : openShown();
      float fade = leaving ? closeFade(shown) : smoother(shown);
      dim(g, c, fade, shown);
      frameFade = leaving ? shown * shown : openSolid(shown);
      HudStack.setFade(frameFade);
      int px = panelX(c);
      int py = panelY(c);
      float size = leaving ? closingSize(shown) : openSize(shown);
      Fx.pop(g, size, c.w / 2.0F, c.h / 2.0F);
      if (leaving && shown <= 0.0F) {
         queueFinish();
      }

      panel(g, px, py);
      if (rail) {
         drawNavigation(g, c, active);
      }
   }

   private static int navigationWidth() {
      return contentW() / Page.values().length;
   }

   private static int navigationX(Fx.Canvas c, Page page) {
      return contentX(c) + page.ordinal() * navigationWidth();
   }

   private static int navigationY(Fx.Canvas c) {
      return panelY(c) + PANEL_H - PAD - NAV_H;
   }

   private static void drawNavigation(GuiGraphicsExtractor g, Fx.Canvas c, Page active) {
      int y = navigationY(c);
      int width = navigationWidth();
      Fx.flat(g, contentX(c), y, contentW(), NAV_H, 9, 0xD20B0D0A, Fx.PANEL_BORDER);
      for (Page page : Page.values()) {
         int x = navigationX(c, page);
         boolean selected = page == active;
         boolean enabled = page != Page.EDIT || editAvailable();
         boolean hover = enabled && !closing() && !dialogOpen && Fx.in(c.mx, c.my, x, y, width, NAV_H);
         float lit = Fx.anim(page, hover, 120);
         int fill = selected ? 0x2146BA34 : Fx.fade(0x1546BA34, lit);
         Fx.round(g, x + 3, y + 3, width - 6, NAV_H - 6, 6, fill);
         if (selected) {
            Fx.round(g, x + 16, y + NAV_H - 4, width - 32, 2, 1, Fx.GREEN);
         }
         float middle = y + NAV_H / 2.0F;
         int color = !enabled ? Fx.DIM : selected || hover ? Fx.TEXT : Fx.TEXT_SOFT;
         int label = x + (width - Fx.textW(page.label, 14, selected) - 23) / 2;
         Fx.icon(g, page.icon, label + 7, middle, 15, color);
         Fx.text(g, page.label, label + 23, middle, 14, selected, color);
      }
   }

   private static void panel(GuiGraphicsExtractor g, int x, int y) {
      Fx.shadow(g, x, y, PANEL_W, PANEL_H, 12);
      Fx.flat(g, x, y, PANEL_W, PANEL_H, 10, 0xE80A0D0B, Fx.TITLE_LINE);
      if (ClientPreferences.flag("menu_background", true)) {
         TitleBackdrop.art(g, x + 5, y + 5, PANEL_W - 10, PANEL_H - 10, Fx.fade(0x35FFFFFF, frameFade));
      }
   }

   public static boolean drawPanelOver(GuiGraphicsExtractor g, Fx.Canvas c, float strength) {
      if (!ClientPreferences.flag("menu_background", true)) {
         return false;
      }

      float fade = Math.max(0.0F, Math.min(1.0F, strength));
      HudStack.setFade(1.0F);
      Fx.flat(g, panelX(c), panelY(c), PANEL_W, PANEL_H, 10, Fx.fade(0xE80A0D0B, fade), 0);
      return true;
   }

   public static float overPanel(float strength, int alpha) {
      float v = Math.max(0.0F, Math.min(1.0F, strength));
      return v / (1.0F - 0.75F * (alpha / 255.0F) * (1.0F - v));
   }

   public static void drawRailBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius) {
      Fx.flat(g, x, y, w, h, radius, 0xDF21451C, Fx.GREEN);
   }

   public static void drawRailBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float strength) {
      if (strength >= 0.995F) {
         drawRailBox(g, x, y, w, h, radius);
      } else if (strength > 0.005F) {
         Fx.flat(g, x, y, w, h, radius, Fx.fade(0xDF21451C, strength), Fx.fade(Fx.GREEN, strength));
      }
   }

   public static boolean editAvailable() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null && mc.player != null;
   }

   public static MenuShell.Page pageAt(Fx.Canvas c, int mx, int my) {
      int y = navigationY(c);
      for (Page page : Page.values()) {
         if (Fx.in(mx, my, navigationX(c, page), y, navigationWidth(), NAV_H)) {
            return page;
         }
      }
      return null;
   }

   public static boolean navigationClick(Fx.Canvas c, int mx, int my, MenuShell.Page current, Screen self) {
      MenuShell.Page hit = pageAt(c, mx, my);
      if (hit == null) {
         return false;
      }

      if (hit == current || closing()) {
         return true;
      }

      if (hit != MenuShell.Page.EDIT) {
         click();
         switch (hit) {
            case MODS:
               go(ClickGUIScreen.getInstance());
               break;
            case FRIENDS:
               SocialsScreen.open(self);
               break;
            case COSMETICS:
               go(new SkinLibraryScreen(self));
               break;
            default:
               go(new ModuleConfigScreen(ClientSettings.shared(), ClickGUIScreen.getInstance()));
         }

         return true;
      } else {
         if (!editAvailable()) {
            return true;
         }

         click();
         go(new HudOverlayScreen(self));
         return true;
      }
   }

   public static float lift(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, Object key, boolean hover) {
      float t = Fx.anim(key, hover, 120);
      if (t > 0.01F) {
         Fx.round(g, x, y, w, h, radius, Fx.alpha(-1, Math.round(15.0F * t)));
      }

      if (hover && Motion.down()) {
         Fx.press(g, x, y, w, h, radius);
      }

      return t;
   }

   public static float hoverLook(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, Object key, boolean hover) {
      float t = Fx.anim(key, hover, 120);
      hoverLayer(g, x, y, w, h, radius, t);
      if (hover && Motion.down()) {
         Fx.press(g, x, y, w, h, radius);
      }

      return t;
   }

   private static void hoverLayer(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float t) {
      if (t > 0.01F) {
         Fx.flat(g, x, y, w, h, radius, Fx.alpha(-1, Math.round(15.0F * t)), Fx.fade(Fx.PLATE_LINE_HOT, t));
      }
   }

   public static int drawTitle(GuiGraphicsExtractor g, int x, int y, int w, Identifier icon, String title, String subtitle) {
      Fx.bar(g, x, y, w, 56, 14, 0.0F);
      int tx = x + 18;
      if (icon != null) {
         Fx.image(g, icon, tx, y + 13, 30, 30, -1);
         tx += 46;
      }

      int tw = Fx.textW(title, 22.0F, true);
      Fx.text(g, title, tx, y + 28.0F, 22.0F, true, -1);
      int dx = tx + tw + 16;
      Fx.rect(g, dx, y + 14, 1, 28, Fx.BAR_BORDER);
      int after = dx + 17;
      if (subtitle != null) {
         Fx.text(g, Fx.fit(subtitle, x + w - 18 - after, 16.0F, false), after, y + 28.0F, 16.0F, false, -6052957);
      }

      return after;
   }

   public static int labelButtonW(String label) {
      return Fx.textW(label, 15.0F, false) + 48;
   }

   public static void drawLabelButton(GuiGraphicsExtractor g, Fx.Canvas c, int x, int y, String label) {
      int w = labelButtonW(label);
      boolean hover = !closing() && !dialogOpen && Fx.in(c.mx, c.my, x, y, w, 56);
      float t = barLook(g, x, y, w, 56, 14, "bar:" + label, hover);
      Fx.textCentered(g, label, x + w / 2.0F, y + 28.0F, 15.0F, false, Fx.mix(-2236963, -1, t));
   }

   public static float barLook(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, Object key, boolean hover) {
      float t = Fx.anim(key, hover, 120);
      Fx.bar(g, x, y, w, h, radius, t);
      if (hover && Motion.down()) {
         Fx.press(g, x, y, w, h, radius);
      }

      return t;
   }

   public static float plateLook(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, Object key, boolean hover) {
      float t = Fx.anim(key, hover, 120);
      Fx.plate(g, x, y, w, h, radius, t);
      if (hover && Motion.down()) {
         Fx.press(g, x, y, w, h, radius);
      }

      return t;
   }

   public static void drawIconButton(GuiGraphicsExtractor g, Fx.Canvas c, int x, int y, String icon) {
      boolean hover = !closing() && !dialogOpen && Fx.in(c.mx, c.my, x, y, 56, 56);
      float t = barLook(g, x, y, 56, 56, 14, "bar-icon:" + icon, hover);
      Fx.icon(g, icon, x + 28.0F, y + 28.0F, 24.0F, Fx.mix(-2236963, -1, t));
   }

   public static void drawChipButton(GuiGraphicsExtractor g, int x, int y, int size, String icon, boolean hover, Object key) {
      float t = plateLook(g, x, y, size, size, 10, key, hover);
      Fx.icon(g, icon, x + size / 2.0F, y + size / 2.0F, 20.0F, Fx.mix(-2829100, -1, t));
   }

   private static MenuShell.HoverOf hoverOf(Object key) {
      if (HOVERS.size() > 512) {
         HOVERS.clear();
      }

      return HOVERS.computeIfAbsent(key, MenuShell.HoverOf::new);
   }

   public static float drawStateButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean on, boolean hover, String label, Object key) {
      float t = Fx.anim(key, on, 160);
      float u = Fx.anim(hoverOf(key), hover, 120);
      Fx.chip(g, x, y, w, h, 10, u, 1.0F - t);
      stateFace(g, x, y, w, h, 10, on, label, t, u, Fx.mix(-2829100, -1, u));
      return t;
   }

   public static float drawBarStateButton(GuiGraphicsExtractor g, int x, int y, int w, boolean on, boolean hover, String label, Object key) {
      float t = Fx.anim(key, on, 160);
      float u = Fx.anim(hoverOf(key), hover, 120);
      if (t < 0.995F) {
         Fx.bar(g, x, y, w, 56, 14, u);
      }

      stateFace(g, x, y, w, 56, 14, on, label, t, u, Fx.mix(-2236963, -1, u));
      return t;
   }

   private static void stateFace(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean on, String label, float t, float u, int offText) {
      Fx.accentButton(g, x, y, w, h, radius, u, t);
      Fx.textCentered(g, label, x + w / 2.0F, y + h / 2.0F, 15.0F, on, Fx.mix(offText, -1, t));
   }

   public static void drawAccentButton(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, String label, boolean hover) {
      Fx.accentButton(g, x, y, w, h, radius, hover);
      if (hover && Motion.down()) {
         Fx.press(g, x, y, w, h, radius);
      }

      Fx.textCentered(g, label, x + w / 2.0F, y + h / 2.0F, 15.0F, true, -1);
   }

   public static void tooltip(GuiGraphicsExtractor g, Fx.Canvas c, Object key, String text) {
      long now = Fx.nowNanos();
      boolean has = key != null && text != null && !text.isEmpty() && !closing() && ClientPreferences.flag("tooltips", true);
      boolean moved = Math.abs(c.mx - tipMx) > 2 || Math.abs(c.my - tipMy) > 2;
      if (!has) {
         tipKey = null;
         tipUp = false;
      } else if (!Objects.equals(key, tipKey)) {
         tipKey = key;
         tipSince = now;
         tipUp = false;
      } else if (!tipUp && moved) {
         tipSince = now;
      }

      if (moved) {
         tipMx = c.mx;
         tipMy = c.my;
      }

      if (has && !tipUp && now - tipSince >= 400000000L) {
         tipUp = true;
         tipLines = Fx.wrap(text, 320, 13.0F, false, 5);
         int w = 24;

         for (String line : tipLines) {
            w = Math.max(w, Fx.textW(line, 13.0F, false) + 24);
         }

         int h = 16 + tipLines.size() * 18;
         int left = panelX(c) + 8;
         int top = panelY(c) + 8;
         tipX = Math.max(left, Math.min(panelX(c) + PANEL_W - 8 - w, c.mx + 16));
         tipY = Math.max(top, Math.min(panelY(c) + PANEL_H - 8 - h, c.my + 20));
      }

      float a = Fx.anim("menu-tooltip", tipUp, 120);
      if (!(a <= 0.01F) && !tipLines.isEmpty()) {
         int w = 24;

         for (String line : tipLines) {
            w = Math.max(w, Fx.textW(line, 13.0F, false) + 24);
         }

         int h = 16 + tipLines.size() * 18;
         g.nextStratum();
         Fx.flat(g, tipX, tipY, w, h, 9, Fx.fade(-234091508, a), Fx.fade(Fx.PLATE_LINE_HOT, a));

         for (int i = 0; i < tipLines.size(); i++) {
            Fx.text(g, tipLines.get(i), tipX + 12, tipY + 17 + i * 18, 13.0F, false, Fx.fade(-2236963, a));
         }
      }
   }

   private record HoverOf(Object control) {
   }

   public interface MenuPage {
   }

   public enum Page {
      MODS(MenuLayout.Page.MODS),
      FRIENDS(MenuLayout.Page.FRIENDS),
      COSMETICS(MenuLayout.Page.COSMETICS),
      EDIT(MenuLayout.Page.EDIT),
      SETTINGS(MenuLayout.Page.SETTINGS);

      public final String label;
      public final String icon;

      Page(MenuLayout.Page page) {
         this.label = page.label;
         this.icon = page.glyph;
      }
   }

   public static final class Pop {
      private long openStart = Fx.nowNanos();
      private long closeStart;
      private boolean drawn;
      private float sizeScale = 1.0F;

      public float shown() {
         return this.closeStart != 0L ? 1.0F - Motion.since(this.closeStart, 170) : Motion.since(this.openStart, 300);
      }

      public boolean closing() {
         return this.closeStart != 0L;
      }

      public boolean gone() {
         return this.closeStart != 0L && Motion.since(this.closeStart, 170) >= 1.0F;
      }

      public float fade() {
         float shown = this.shown();
         return this.closeStart != 0L ? shown * shown : MenuShell.openSolid(shown);
      }

      public void onSurface(float solid) {
         HudStack.onSurface(solid, MenuShell.frameFade);
      }

      public void close() {
         if (this.closeStart == 0L) {
            float shown = Motion.since(this.openStart, 300);
            float from = 1.0F;
            this.sizeScale = 1.0F;
            if (shown < 1.0F) {
               from = Math.max(0.001F, (float)Math.sqrt(MenuShell.openSolid(shown)));
               float grown = MenuShell.closeSize(from) - 0.955F;
               this.sizeScale = grown > 1.0E-6F ? (MenuShell.openSize(shown) - 0.955F) / grown : 0.0F;
            }

            this.closeStart = Fx.nowNanos() - Math.round((1.0F - from) * 170.0F * 1000000.0);
         }
      }

      public void begin(GuiGraphicsExtractor g, Fx.Canvas c) {
         if (!this.drawn && this.closeStart == 0L) {
            this.openStart = Fx.nowNanos();
            this.drawn = true;
         }

         boolean leaving = this.closeStart != 0L;
         float shown = this.shown();
         MenuShell.frameFade = this.fade();
         MenuShell.drawWindowDim(g, c, MenuShell.frameFade, 0);
         HudStack.setFade(MenuShell.frameFade);
         float size = leaving ? Math.max(0.5F, Math.min(1.0F, 0.955F + (MenuShell.closeSize(shown) - 0.955F) * this.sizeScale)) : MenuShell.openSize(shown);
         Fx.pop(g, size, c.w / 2.0F, c.h / 2.0F);
      }

      public void end() {
         Fx.popEnd();
         HudStack.offSurface();
         HudStack.endFade();
         MenuShell.frameFade = 1.0F;
         MenuShell.dialogOpen = false;
      }
   }

}
