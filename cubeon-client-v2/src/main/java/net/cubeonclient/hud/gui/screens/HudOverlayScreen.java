package net.cubeonclient.hud.gui.screens;

import com.cubeon.client.ui.MenuLayout;
import com.cubeon.client.hud.CubeonHud;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.HudEditorSupport;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.HudAlignment;
import net.cubeonclient.hud.layout.HudControls;
import net.cubeonclient.hud.layout.HudEditorLabel;
import net.cubeonclient.hud.layout.HudPosition;
import net.cubeonclient.hud.layout.HudResize;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudOverlayScreen extends Screen {
   private static final int BAR_TOP = MenuLayout.EDITOR_TOP;
   private static final int BAR_H = MenuLayout.EDITOR_H;
   private static final int BAR_PAD = MenuLayout.EDITOR_PAD;
   private static final int BUTTON_H = MenuLayout.EDITOR_BUTTON;
   private static final int BAR_EDGE = MenuLayout.EDITOR_EDGE;
   private static final int TITLE_GAP = 20;
   private static final int TOOL_GAP = MenuLayout.EDITOR_GAP;
   private static final int DONE_GAP = MenuLayout.EDITOR_DONE_GAP;
   private static final String BAR_TITLE = "Editing HUD layout";
   private static final String DONE = "Done";
   private static final int W_DONE = 0;
   private static final String[][] HELP_ROWS = new String[][]{
      {"Left-drag", "Select and move (snaps into line)"},
      {"Shift + drag", "Move freely, no snapping"},
      {"Right-drag", "Select several items"},
      {"Right-click", "Item menu"},
      {"Scroll", "Resize selected item"},
      {"+ / -", "Resize selected item"},
      {"0 or Space", "Reset size"},
      {"Arrow keys", "Move (Shift 1 px, Ctrl 10 px)"},
      {"Tab", "Select next item"},
      {"S", "Grid on / off"},
      {"A", "Guides and snapping on / off"},
      {"Shift + scroll", "Grid size"},
      {"Ctrl + Z / Y", "Undo / redo"},
      {null, "Back to the menu"},
      {"Esc", "Back to the game"}
   };
   private final List<HudOverlayScreen.DraggableModule> draggables = new ArrayList<>();
   private final List<Module> moduleList = new ArrayList<>();
   private final HudEditorSupport editor = new HudEditorSupport(() -> this.moduleList, this::markDirty);
   private HudOverlayScreen.DraggableModule dragging = null;
   private boolean dragMoved;
   private HudOverlayScreen.DraggableModule selected = null;
   private HudOverlayScreen.DraggableModule configTarget = null;
   private int dragOffsetX;
   private int dragOffsetY;
   private int heldButton = -1;
   private HudOverlayScreen.DraggableModule heldItem;
   private double heldX;
   private double heldY;
   private static final int W_UNDO = 10;
   private static final int W_RESET = 11;
   private static final int W_REDO = 12;
   private static final int[] TOOLS = new int[]{10, 12, 11};
   private static final String[] TOOL_ICONS = new String[]{"\ue166", "\ue15a", "\uf053"};
   private static final String[] TOOL_KEYS = new String[]{"hud-editor-undo", "hud-editor-redo", "hud-editor-reset"};
   private static final int TOOL_OFF = Fx.PLATE_LINE_HOT;
   private HudOverlayScreen.DraggableModule pickedLast;
   private double pickedX;
   private double pickedY;
   private boolean pickedMoved;
   private HudOverlayScreen.DraggableModule cycleTo;
   private double contextX;
   private double contextY;
   private HudOverlayScreen.DraggableModule wheelItem;
   private long wheelAt;
   private static final long WHEEL_HOLD_NANOS = 500000000L;
   private boolean editorKeyHeld;
   private boolean editorKeyUsed;
   private boolean openedByHeldKey;
   private HudOverlayScreen.DraggableModule resizing = null;
   private HudResize resizeGesture;
   private boolean snapToGrid = ClientPreferences.snap();
   private boolean showGuides = ClientPreferences.guides();
   private int gridSize = ClientPreferences.snapDistance();
   private int snapKeyHeld;
   private int guidesKeyHeld;
   private static final int LETTER_S = 115;
   private boolean preferencesWaiting;
   private final Set<Integer> activeGuidesX = new HashSet<>();
   private final Set<Integer> activeGuidesY = new HashSet<>();
   private final Set<Integer> shownGuidesX = new HashSet<>();
   private final Set<Integer> shownGuidesY = new HashSet<>();
   private boolean configPanelOpen = false;
   private static final int CONFIG_PANEL_WIDTH = 240;
   private static final int CONFIG_HEADER = 48;
   private static final int CONFIG_ROW = 36;
   private static final String[][] CONFIG_ACTIONS = new String[][]{
      {"\uf053", "Reset Position"}, {"\ue00f", "Center Horizontal"}, {"\ue011", "Center Vertical"}, {"\ue429", "Full Settings..."}
   };
   private static final int CONFIG_PANEL_HEIGHT = 48 + CONFIG_ACTIONS.length * 36 + 8;
   public static final int DIM_ALPHA = 38;
   private boolean entrance;
   private boolean dimEnters;
   private long openedAt;
   private static final long OPEN_NANOS = 250000000L;
   private final HudOverlayScreen.Fade chromeFade = new HudOverlayScreen.Fade(160, 120, true);
   private final HudOverlayScreen.Fade menuFade = new HudOverlayScreen.Fade(140, 100, false);
   private final HudOverlayScreen.Fade guideFade = new HudOverlayScreen.Fade(100, 100, false);
   private boolean resetAsking;
   private final HudOverlayScreen.Fade askFade = new HudOverlayScreen.Fade(120, 100, false);
   private int[][] askBoxes;
   private static final String ASK_TEXT = "Reset the whole layout?";
   private static final long GLIDE_NANOS = 160000000L;
   private static final int SNAP_CATCH_PIXELS = 8;
   private static final int SNAP_HOLD_PIXELS = 11;
   private String toastText;
   private long toastAt;
   private static final long TOAST_IN_NANOS = 120000000L;
   private static final long TOAST_HOLD_NANOS = 1600000000L;
   private static final long TOAST_OUT_NANOS = 450000000L;
   private Module sizeTagItem;
   private String sizeTagText;
   private long sizeTagAt;
   private static final long SIZE_TAG_HOLD_NANOS = 1200000000L;
   private static final long SIZE_TAG_OUT_NANOS = 300000000L;
   private static final int UNDO_STEPS = 20;
   private final List<Module> undoItems = new ArrayList<>();
   private final ArrayDeque<HudOverlayScreen.Snapshot> undoSteps = new ArrayDeque<>();
   private final ArrayDeque<HudOverlayScreen.Snapshot> redoSteps = new ArrayDeque<>();
   private HudOverlayScreen.Snapshot committed;
   private boolean dirty;
   private long dirtyAt;
   private static final long IDLE_SAVE_NANOS = 400000000L;
   private HudOverlayScreen.Snapshot written;
   private static final float SCALE_STEP = 0.1F;
   private static final float MIN_SCALE = 0.5F;
   private static final float MAX_SCALE = 10.0F;
   private final Screen returnScreen;
   private int[] barBox;

   public HudOverlayScreen() {
      this(null);
   }

   public HudOverlayScreen(Screen returnScreen) {
      super(Component.literal("CubeOn Client"));
      this.returnScreen = returnScreen;
      this.entrance = Minecraft.getInstance().gui.screen() == null;
      this.dimEnters = this.entrance;
      this.openedAt = System.nanoTime();

      try {
         KeybindManager keys = KeybindManager.getInstance();
         KeyMapping[] shortcuts = keys == null ? null : keys.clientShortcuts();
         int code = shortcuts != null && shortcuts.length != 0 ? KeybindManager.codeOf(shortcuts[0]) : 0;
         this.openedByHeldKey = code > 0 && GameplayInput.isHeld(code);
      } catch (RuntimeException e) {
         this.openedByHeldKey = false;
      }
   }

   public void enterFromMenu() {
      this.entrance = true;
      this.dimEnters = false;
      this.openedAt = System.nanoTime();
   }

   private int screenWidth() {
      return DisplaySpace.width();
   }

   private int screenHeight() {
      return DisplaySpace.height();
   }

   private float ui() {
      return Math.max(0.6F, Math.min(this.screenWidth() / 1920.0F, this.screenHeight() / 1080.0F));
   }

   private int handleSize() {
      return Math.round(14.0F * this.ui());
   }

   private int chipSize() {
      return Math.round(28.0F * this.ui());
   }

   private static float easeOut(float t) {
      float left = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - left * left * left;
   }

   private boolean isShiftKeyDown() {
      return InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229);
   }

   protected void init() {
      this.snapToGrid = ClientPreferences.snap();
      this.showGuides = ClientPreferences.guides();
      this.gridSize = ClientPreferences.snapDistance();
      this.draggables.clear();
      this.moduleList.clear();
      this.editor.input.clear();
      this.editor.input.ownControls = true;
      String menuKey = MenuShell.editorKeyName();
      String[][] rows = new String[HELP_ROWS.length][];

      for (int i = 0; i < rows.length; i++) {
         rows[i] = HELP_ROWS[i][0] == null ? new String[]{menuKey, HELP_ROWS[i][1]} : HELP_ROWS[i];
      }

      this.editor.input.help.setRows(rows);
      this.editor.input.help.setMaxScale(this.ui());
      this.editor.layout();
      this.dragging = this.resizing = this.selected = this.configTarget = null;
      this.dragMoved = false;
      this.resizeGesture = null;
      this.heldButton = -1;
      this.heldItem = this.pickedLast = this.wheelItem = null;
      this.editorKeyHeld = false;
      this.snapKeyHeld = InputConstants.isKeyDown(22) ? 22 : 0;
      this.guidesKeyHeld = InputConstants.isKeyDown(4) ? 4 : 0;
      this.resetAsking = false;
      this.askBoxes = null;
      this.barBox = null;
      this.activeGuidesX.clear();
      this.activeGuidesY.clear();
      this.configPanelOpen = false;
      this.undoItems.clear();

      for (Module module : CubeOnClientMod.getInstance().getModuleManager().getModules()) {
         if (module.isHudVisible() || !module.isHudPieceShown()) {
            CubeonHud.importLayout(module);
            this.undoItems.add(module);
            if (module.isHudPieceOn()) {
               this.draggables.add(new HudOverlayScreen.DraggableModule(module));
               this.moduleList.add(module);
            }
         }
      }

      if (this.committed != null && this.committed.places.length == this.undoItems.size()) {
         this.commit();
      } else {
         this.undoSteps.clear();
         this.redoSteps.clear();
         this.committed = this.snapshot();
      }

      if (this.written == null) {
         this.written = this.committed;
      }
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      int pxMouseX = DisplaySpace.mouseX(mouseX);
      int pxMouseY = DisplaySpace.mouseY(mouseY);
      long now = System.nanoTime();
      DisplaySpace.push(graphics);
      this.syncSelected();
      if (this.dirty && this.dragging == null && this.resizing == null && now - this.dirtyAt > 400000000L) {
         this.flush();
      }

      float open = this.entrance ? easeOut((float)(now - this.openedAt) / 2.5E8F) : 1.0F;
      float carried = this.chromeFade.get(this.dragging == null || !this.dragMoved);
      float chrome = carried * open;
      int dim = Math.round(38.0F * (this.dimEnters ? chrome : carried));
      if (dim > 0) {
         graphics.fill(0, 0, this.screenWidth(), this.screenHeight(), dim << 24);
      }

      boolean guiding = this.dragging != null && this.showGuides && (!this.activeGuidesX.isEmpty() || !this.activeGuidesY.isEmpty());
      if (guiding) {
         this.shownGuidesX.clear();
         this.shownGuidesX.addAll(this.activeGuidesX);
         this.shownGuidesY.clear();
         this.shownGuidesY.addAll(this.activeGuidesY);
      }

      float guides = this.guideFade.get(guiding);
      if (guides > 0.0F) {
         HudStack.setFade(guides);

         try {
            this.renderAlignmentGuides(graphics);
         } finally {
            HudStack.endFade();
         }
      }

      boolean free = this.dragging == null && this.resizing == null && !this.configPanelOpen;
      boolean onAsk = free && this.overAsk(pxMouseX, pxMouseY);
      int onBar = free && !onAsk && !this.editor.input.help.contains(pxMouseX, pxMouseY) && !this.onSelected(pxMouseX, pxMouseY)
         ? this.barButtonAt(pxMouseX, pxMouseY)
         : -1;
      HudOverlayScreen.DraggableModule hot = this.dragging != null
         ? this.dragging
         : (
            this.resizing != null
               ? this.resizing
               : (onAsk ? null : (this.controlAt(pxMouseX, pxMouseY) ? this.selected : (onBar >= 0 ? null : this.itemAt(pxMouseX, pxMouseY))))
         );

      for (HudOverlayScreen.DraggableModule dm : this.draggables) {
         if (dm != this.selected) {
            this.renderDraggableModule(graphics, dm, pxMouseX, pxMouseY, dm == hot);
         }
      }

      if (chrome > 0.0F) {
         this.renderTopBar(graphics, onBar, chrome, open);
      }

      if (this.selected != null) {
         this.renderDraggableModule(graphics, this.selected, pxMouseX, pxMouseY, this.selected == hot);
      }

      this.renderSizeTag(graphics, now);
      this.renderMessage(graphics, now);
      float ask = this.askFade.get(this.resetAsking);
      if (ask > 0.0F) {
         this.renderAsk(graphics, pxMouseX, pxMouseY, ask);
      } else {
         this.askBoxes = null;
      }

      float menu = this.menuFade.get(this.configPanelOpen && this.configTarget != null && this.dragging == null);
      if (menu > 0.0F && this.configTarget != null) {
         this.renderConfigPanel(graphics, pxMouseX, pxMouseY, menu);
      } else if (!this.configPanelOpen) {
         this.configTarget = null;
      }

      super.extractRenderState(graphics, mouseX, mouseY, delta);
      this.editor.render(graphics, pxMouseX, pxMouseY);
      DisplaySpace.pop(graphics);
   }

   private int[] barBoxes() {
      int doneW = Fx.textW(DONE, 15.0F, true) + 2 * BAR_PAD;
      int tools = TOOLS.length * BUTTON_H + (TOOLS.length - 1) * TOOL_GAP;
      int w = BAR_PAD + Fx.textW(BAR_TITLE, 15.0F, false) + TITLE_GAP + tools + DONE_GAP + doneW + BAR_EDGE;
      int x = Fx.designW() / 2 - w / 2;
      int doneX = x + w - BAR_EDGE - doneW;
      return new int[]{x, BAR_TOP, w, BAR_H, doneX - DONE_GAP - tools, BAR_TOP + (BAR_H - BUTTON_H) / 2, doneX, doneW};
   }

   private static int toolX(int[] bar, int index) {
      return bar[4] + index * (BUTTON_H + TOOL_GAP);
   }

   private static int design(double pixels) {
      return (int)Math.round(pixels / Fx.designScale());
   }

   private int barButtonAt(double mouseX, double mouseY) {
      int[] b = this.barBox;
      if (b == null) {
         return -1;
      }

      int mx = design(mouseX);
      int my = design(mouseY);

      for (int i = 0; i < TOOLS.length; i++) {
         if (Fx.in(mx, my, toolX(b, i), b[5], BUTTON_H, BUTTON_H)) {
            return TOOLS[i];
         }
      }

      return Fx.in(mx, my, b[6], b[5], b[7], BUTTON_H) ? 0 : -1;
   }

   private void renderTopBar(GuiGraphicsExtractor graphics, int under, float fade, float open) {
      float s = Fx.designScale();
      int rise = Math.round((1.0F - open) * 16.0F);
      graphics.pose().pushMatrix();
      graphics.pose().scale(s, s);
      Fx.sync(graphics);
      int[] b = this.barBoxes();
      this.barBox = b;
      int y = b[5] - rise;
      HudStack.setFade(fade);

      try {
         Fx.glassPlate(graphics, b[0], b[1] - rise, b[2], b[3], 14, 0.0F);
         Fx.text(graphics, "Editing HUD layout", b[0] + 20, b[1] - rise + 27.0F, 15.0F, false, -1);

         for (int i = 0; i < TOOLS.length; i++) {
            int which = TOOLS[i];
            int x = toolX(b, i);
            boolean usable = this.toolUsable(which);
            float lit = which == 11 && this.resetAsking ? 1.0F : Fx.anim(TOOL_KEYS[i], usable && under == which, 120);
            Fx.plate(graphics, x, y, BUTTON_H, BUTTON_H, 10, lit);
            Fx.icon(graphics, TOOL_ICONS[i], x + 18.0F, y + 18.0F, 20.0F, usable ? Fx.mix(-2236963, -1, lit) : Fx.PLATE_LINE_HOT);
         }

         Fx.accentButton(graphics, b[6], y, b[7], BUTTON_H, 10, under == 0);
         Fx.textCentered(graphics, "Done", b[6] + b[7] / 2.0F, y + 18.0F, 15.0F, true, -1);
      } finally {
         HudStack.endFade();
         graphics.pose().popMatrix();
      }
   }

   private void backToMenu() {
      if (this.returnScreen == null) {
         ClickGUIScreen.openFromEditor();
      } else {
         Minecraft.getInstance().gui.setScreen(this.returnScreen);
         MenuShell.openedOverDim(38);
      }
   }

   private void toggleSnap() {
      this.snapToGrid = !this.snapToGrid;
      ClientPreferences.set("snapping", this.snapToGrid);
      this.savePreferencesSoon();
      this.toast(this.snapToGrid ? "Grid on" : "Grid off");
   }

   private void toggleGuides() {
      this.showGuides = !this.showGuides;
      ClientPreferences.set("alignment_guides", this.showGuides);
      this.savePreferencesSoon();
      this.toast(this.showGuides ? "Guides and snapping on" : "Guides and snapping off");
   }

   private void savePreferencesSoon() {
      this.preferencesWaiting = true;
      CubeOnClientMod.getInstance().getModuleManager().requestPreferencesSave(false);
   }

   private void toast(String text) {
      long now = System.nanoTime();
      boolean showing = this.toastText != null && now - this.toastAt < 1600000000L;
      this.toastText = text;
      this.toastAt = showing ? now - 120000000L : now;
   }

   private void toastSize(Module module) {
      this.sizeTag(module, String.format("%.0f%%", module.getHudScale() * 100.0F));
   }

   private void sizeTag(Module module, String text) {
      long now = System.nanoTime();
      boolean showing = this.sizeTagItem == module && now - this.sizeTagAt < 1200000000L;
      this.sizeTagItem = module;
      this.sizeTagText = text;
      this.sizeTagAt = showing ? now - 120000000L : now;
   }

   private static float messageFade(long age, long hold, long out) {
      float in = Math.min(1.0F, (float)age / 1.2E8F);
      return in * (1.0F - Math.max(0.0F, Math.min(1.0F, (float)(age - hold) / (float)out)));
   }

   private boolean toolUsable(int which) {
      if (which == 10) {
         return !this.undoSteps.isEmpty() || this.dirty;
      } else {
         return which != 12 ? this.resetOffered() : !this.redoSteps.isEmpty() && !this.dirty;
      }
   }

   private boolean resetOffered() {
      return !this.draggables.isEmpty();
   }

   private void askReset(boolean open) {
      if (!open || this.resetOffered()) {
         if (open && this.editor.input.help.isOpen()) {
            int[] geo = this.editor.input.help.geometry();
            this.editor.input.help.click(geo[0] + 1, geo[1] + 1, 0);
            this.editor.input.help.release(0);
         }

         this.resetAsking = open;
      }
   }

   private boolean overAsk(double mouseX, double mouseY) {
      int[][] boxes = this.askBoxes;
      return this.resetAsking && boxes != null && inBox(design(mouseX), design(mouseY), boxes[0]);
   }

   private static boolean inBox(double mouseX, double mouseY, int[] box) {
      return mouseX >= box[0] && mouseX < box[0] + box[2] && mouseY >= box[1] && mouseY < box[1] + box[3];
   }

   private void renderAsk(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float shown) {
      int[] bar = this.barBox;
      if (bar == null) {
         this.askBoxes = null;
      } else {
         float eased = easeOut(shown);
         graphics.nextStratum();
         graphics.pose().pushMatrix();
         graphics.pose().scale(Fx.designScale(), Fx.designScale());
         Fx.sync(graphics);
         int pad = 14;
         int buttonH = 34;
         int resetW = Fx.textW("Reset", 15.0F, true) + 36;
         int cancelW = Fx.textW("Cancel", 15.0F, false) + 32;
         int w = pad * 2 + Math.max(Fx.textW("Reset the whole layout?", 15.0F, false), resetW + 8 + cancelW);
         int h = pad * 2 + 18 + 12 + buttonH;
         int middle = toolX(bar, TOOLS.length - 1) + 18;
         int x = Math.max(8, Math.min(Fx.designW() - 8 - w, middle - w / 2));
         int y = bar[1] + bar[3] + 10;
         int by = y + pad + 30;
         this.askBoxes = new int[][]{{x, y, w, h}, {x + pad, by, resetW, buttonH}, {x + pad + resetW + 8, by, cancelW, buttonH}};
         int mx = design(mouseX);
         int my = design(mouseY);
         boolean overReset = this.resetAsking && inBox(mx, my, this.askBoxes[1]);
         boolean overCancel = this.resetAsking && inBox(mx, my, this.askBoxes[2]);
         float resetLit = Fx.anim("hud-editor-ask-reset", overReset, 120);
         float cancelLit = Fx.anim("hud-editor-ask-cancel", overCancel, 120);
         graphics.pose().translate(0.0F, -Math.round(6.0F * (1.0F - eased)));
         HudStack.setFade(eased);

         try {
            Fx.round(graphics, x - 1, y + 4, w + 2, h + 2, 13, 1073741824);
            Fx.plate(graphics, x, y, w, h, 12, 0.0F);
            Fx.text(graphics, "Reset the whole layout?", x + pad, y + pad + 9, 15.0F, false, -1);
            Fx.accentButton(graphics, this.askBoxes[1][0], by, resetW, buttonH, 9, resetLit, 1.0F);
            Fx.textCentered(graphics, "Reset", this.askBoxes[1][0] + resetW / 2.0F, by + buttonH / 2.0F, 15.0F, true, -1);
            Fx.flat(
               graphics,
               this.askBoxes[2][0],
               by,
               cancelW,
               buttonH,
               9,
               Fx.mix(Fx.CARD, Fx.CARD_HOVER, cancelLit),
               Fx.mix(Fx.CHIP_HOVER, Fx.PLATE_LINE_HOT, cancelLit),
               cancelLit
            );
            Fx.textCentered(graphics, "Cancel", this.askBoxes[2][0] + cancelW / 2.0F, by + buttonH / 2.0F, 15.0F, false, Fx.mix(-2236963, -1, cancelLit));
         } finally {
            HudStack.endFade();
            graphics.pose().popMatrix();
         }
      }
   }

   private void resetLayout() {
      this.commit();

      for (HudOverlayScreen.DraggableModule dm : this.draggables) {
         int[] from = dm.module.getHudBounds();
         dm.module.resetHudScale();
         dm.module.resetHudPlacement();
         CubeonHud.importLayout(dm.module);
         this.getEditBounds(dm);
         this.glide(dm, from);
      }

      this.dragging = this.resizing = null;
      this.resizeGesture = null;
      this.configPanelOpen = false;
      this.editor.layout();
      this.syncSelected();
      HudStack.touch();
      this.markDirty();
      this.flush();
   }

   private void renderMessage(GuiGraphicsExtractor graphics, long now) {
      if (this.toastText != null) {
         long age = now - this.toastAt;
         float fade = messageFade(age, 1600000000L, 450000000L);
         if (fade <= 0.0F) {
            if (age > 1600000000L) {
               this.toastText = null;
            }
         } else {
            this.editor.layout();
            int[] help = this.editor.input.help.geometry();
            Fx.sync(graphics);
            float x = help[0] + help[2] + 14;
            float midY = help[1] + help[2] / 2.0F;
            double gui = Minecraft.getInstance().getWindow().getGuiScale();
            if (x + Fx.textW(this.toastText, 15.0F, false) > this.screenWidth() / 2.0F - 120.0 * gui - 8.0) {
               x = help[0];
               midY = help[1] - 16;
            }

            HudStack.setFade(fade);

            try {
               Fx.text(graphics, this.toastText, x, midY + 1.0F, 15.0F, false, -1728053248);
               Fx.text(graphics, this.toastText, x, midY, 15.0F, false, -1);
            } finally {
               HudStack.endFade();
            }
         }
      }
   }

   private void renderSizeTag(GuiGraphicsExtractor graphics, long now) {
      if (this.sizeTagItem != null) {
         HudOverlayScreen.DraggableModule dm = null;

         for (HudOverlayScreen.DraggableModule each : this.draggables) {
            if (each.module == this.sizeTagItem) {
               dm = each;
            }
         }

         if (dm != null && this.resizing == dm) {
            this.sizeTagAt = Math.max(this.sizeTagAt, now - 120000000L);
         }

         long age = now - this.sizeTagAt;
         float fade = dm == null ? 0.0F : messageFade(age, 1200000000L, 300000000L);
         if (!(fade <= 0.0F)) {
            Fx.sync(graphics);
            int h = 26;
            int w = Fx.textW(this.sizeTagText, 14.0F, false) + 18;
            int[] bounds = dm.bounds != null ? dm.bounds : this.getEditBounds(dm);
            int gap = 8;
            int x = bounds[0] + bounds[2] + gap;
            if (this.chipsShown(dm)) {
               int[][] chips = this.chips(dm, bounds);
               if (chips[1][0] >= bounds[0] + bounds[2] && chips[1][1] < bounds[1] + bounds[3]) {
                  x = chips[1][0] + chips[1][2] + gap;
               }
            }

            if (x + w > this.screenWidth() - gap) {
               x = bounds[0] - gap - w;
            }

            x = Math.max(gap, x);
            int y = Math.max(gap, Math.min(bounds[1] + bounds[3] - h, this.screenHeight() - h - gap));
            HudStack.setFade(fade);

            try {
               Fx.glassPlate(graphics, x, y, w, h, 7, 0.0F);
               Fx.textCentered(graphics, this.sizeTagText, x + w / 2.0F, y + h / 2.0F, 14.0F, false, -1);
            } finally {
               HudStack.endFade();
            }
         } else {
            if (dm == null || age > 1200000000L) {
               this.sizeTagItem = null;
            }
         }
      }
   }

   private boolean chipsShown(HudOverlayScreen.DraggableModule dm) {
      return dm == this.selected && this.dragging == null && this.resizing == null && !this.configPanelOpen && this.editor.input.selection.size() == 1;
   }

   private void renderAlignmentGuides(GuiGraphicsExtractor graphics) {
      for (int x : this.shownGuidesX) {
         CubeOnUI.hudGuide(graphics, x, true, this.screenHeight());
      }

      for (int y : this.shownGuidesY) {
         CubeOnUI.hudGuide(graphics, y, false, this.screenWidth());
      }
   }

   private void renderDraggableModule(GuiGraphicsExtractor graphics, HudOverlayScreen.DraggableModule dm, int mouseX, int mouseY, boolean hovered) {
      int[] bounds = dm.bounds != null ? dm.bounds : this.getEditBounds(dm);
      if (dm.glidePending) {
         dm.glidePending = false;
         dm.glideX = dm.glideFrom[0] - bounds[0];
         dm.glideY = dm.glideFrom[1] - bounds[1];
         dm.glideAt = System.nanoTime();
      }

      int offsetX = 0;
      int offsetY = 0;
      if (dm.glideAt != 0L) {
         float t = (float)(System.nanoTime() - dm.glideAt) / 1.6E8F;
         if (t >= 1.0F) {
            dm.glideAt = 0L;
         } else {
            float left = 1.0F - easeOut(t);
            offsetX = Math.round(dm.glideX * left);
            offsetY = Math.round(dm.glideY * left);
         }
      }

      boolean isSelected = this.editor.selected(dm.module);
      graphics.pose().pushMatrix();
      if (offsetX != 0 || offsetY != 0) {
         graphics.pose().translate(offsetX, offsetY);
      }

      try {
         float shown = HudStack.shown(dm.module);
         if (shown < 1.0F && dm.module.getCategory() == Category.HUD) {
            HudStack.setFade(easeOut(shown));
         }

         try {
            if (!CubeonHud.drawEditorPreview(graphics, dm.module)) {
               dm.module.onRender(graphics, 0.0F);
            }
         } finally {
            HudStack.endFade();
         }

         if (isSelected || hovered) {
            dm.highlightSelected = isSelected;
         }

         float highlight = dm.highlight.get(isSelected || hovered);
         float handles = dm.handles.get(isSelected);

         try {
            if (highlight > 0.0F) {
               HudStack.setFade(highlight);
               CubeOnUI.hudOutline(graphics, bounds, dm.highlightSelected, !dm.highlightSelected);
            }

            if (handles > 0.0F) {
               HudStack.setFade(handles);
               CubeOnUI.hudHandles(graphics, bounds, this.handleSize());
            }
         } finally {
            HudStack.endFade();
         }
      } finally {
         graphics.pose().popMatrix();
      }

      if (dm == this.selected && this.dragging == null && this.resizing == null && !this.configPanelOpen && this.editor.input.selection.size() == 1) {
         int[][] chips = this.chips(dm, bounds);
         int radius = Math.round(7.0F * this.ui());
         if (chips[0][2] > 0) {
            boolean over = HudControls.contains(chips[0], mouseX, mouseY);
            Fx.glassPlate(graphics, chips[0][0], chips[0][1], chips[0][2], chips[0][3], radius, over ? 1.0F : 0.0F);
            Fx.icon(graphics, "\ue8b8", chips[0][0] + chips[0][2] / 2.0F, chips[0][1] + chips[0][3] / 2.0F, 16.0F * this.ui(), over ? -1 : -2236963);
         }

         boolean over = HudControls.contains(chips[1], mouseX, mouseY);
         Fx.glassPlate(graphics, chips[1][0], chips[1][1], chips[1][2], chips[1][3], radius, over ? 1.0F : 0.0F);
         Fx.textCentered(graphics, "Hide", chips[1][0] + chips[1][2] / 2.0F, chips[1][1] + chips[1][3] / 2.0F, 13.0F * this.ui(), false, over ? -1 : -2236963);
      }
   }

   private int[][] chips(HudOverlayScreen.DraggableModule dm, int[] bounds) {
      int size = this.chipSize();
      boolean beside = dm.module.usesDefaultHudPosition() && HudStack.contains(dm.module.getName());
      return HudControls.chips(
         bounds, this.screenWidth(), this.screenHeight(), this.hasSettings(dm) ? size : 0, size * 2, size, Math.max(2, Math.round(6.0F * this.ui())), beside
      );
   }

   private void renderConfigPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float fade) {
      float ui = this.ui();
      float eased = easeOut(fade);
      int panelX = this.configPanelX();
      int panelY = this.configPanelY();
      int mx = Math.round((mouseX - panelX) / ui);
      int my = Math.round((mouseY - panelY) / ui);
      graphics.nextStratum();
      graphics.pose().pushMatrix();
      graphics.pose().translate(panelX, panelY + Math.round(6.0F * ui * (1.0F - eased)));
      graphics.pose().scale(ui, ui);
      HudStack.setFade(eased);

      try {
         Fx.round(graphics, -1, 4, 242, CONFIG_PANEL_HEIGHT + 2, 13, 1073741824);
         Fx.plate(graphics, 0, 0, 240, CONFIG_PANEL_HEIGHT, 12, 0.0F);
         Fx.text(graphics, Fx.fit(this.configTarget.module.getHudPieceName(), 208, 16.0F, true), 16.0F, 25.0F, 16.0F, true, -1);

         for (int i = 0; i < CONFIG_ACTIONS.length; i++) {
            int rowY = 48 + i * 36;
            boolean hover = this.configPanelOpen && Fx.in(mx, my, 6, rowY, 228, 34);
            if (hover) {
               Fx.round(graphics, 6, rowY, 228, 34, 8, 318767103);
            }

            int color = i == 3 ? 0xFF46BA34 : (hover ? -1 : -2236963);
            Fx.icon(graphics, CONFIG_ACTIONS[i][0], 26.0F, rowY + 17.0F, 18.0F, color);
            Fx.text(graphics, CONFIG_ACTIONS[i][1], 46.0F, rowY + 17.0F, 15.0F, false, color);
         }
      } finally {
         HudStack.endFade();
         graphics.pose().popMatrix();
      }
   }

   private int configPanelWidth() {
      return Math.round(240.0F * this.ui());
   }

   private int configPanelHeight() {
      return Math.round(CONFIG_PANEL_HEIGHT * this.ui());
   }

   private int configPanelX() {
      int[] bounds = this.configTarget.module.getHudBounds();
      int gap = Math.round(10.0F * this.ui());
      int width = this.configPanelWidth();
      int x = bounds[0] + bounds[2] + gap;
      if (x + width > this.screenWidth() - gap && bounds[0] - gap - width >= gap) {
         x = bounds[0] - gap - width;
      }

      return Math.max(gap, Math.min(x, this.screenWidth() - width - gap));
   }

   private int configPanelY() {
      int gap = Math.round(10.0F * this.ui());
      return Math.max(gap, Math.min(this.configTarget.module.getHudBounds()[1], this.screenHeight() - this.configPanelHeight() - gap));
   }

   private boolean insideConfigPanel(double mouseX, double mouseY) {
      int panelX = this.configPanelX();
      int panelY = this.configPanelY();
      return mouseX >= panelX && mouseX < panelX + this.configPanelWidth() && mouseY >= panelY && mouseY < panelY + this.configPanelHeight();
   }

   private void syncSelected() {
      HudPosition primary = this.editor.primary();
      this.selected = null;
      if (primary != null) {
         for (HudOverlayScreen.DraggableModule dm : this.draggables) {
            if (dm.module == primary) {
               this.selected = dm;
               return;
            }
         }
      }
   }

   private HudOverlayScreen.DraggableModule itemAt(double mouseX, double mouseY) {
      HudOverlayScreen.DraggableModule best = null;
      long bestArea = Long.MAX_VALUE;

      for (int i = this.draggables.size() - 1; i >= 0; i--) {
         HudOverlayScreen.DraggableModule dm = this.draggables.get(i);
         int[] bounds = dm.module.getHudBounds();
         if (HudControls.contains(bounds, mouseX, mouseY)) {
            long area = (long)bounds[2] * bounds[3];
            if (area < bestArea) {
               best = dm;
               bestArea = area;
            }
         }
      }

      return best;
   }

   private List<HudOverlayScreen.DraggableModule> itemsAt(double mouseX, double mouseY) {
      List<HudOverlayScreen.DraggableModule> found = new ArrayList<>();

      for (int i = this.draggables.size() - 1; i >= 0; i--) {
         HudOverlayScreen.DraggableModule dm = this.draggables.get(i);
         int[] bounds = this.getEditBounds(dm);
         if (HudControls.contains(bounds, mouseX, mouseY)) {
            found.add(dm);
         }
      }

      found.sort((a, b) -> Long.compare((long)a.width * a.height, (long)b.width * b.height));
      return found;
   }

   private void pick(double mouseX, double mouseY) {
      if (this.editor.input.selection.size() > 1) {
         for (HudOverlayScreen.DraggableModule dm : this.draggables) {
            if (this.editor.selected(dm.module) && HudControls.contains(dm.module.getHudBounds(), mouseX, mouseY)) {
               this.pickedLast = null;
               return;
            }
         }
      }

      List<HudOverlayScreen.DraggableModule> under = this.itemsAt(mouseX, mouseY);
      if (under.isEmpty()) {
         this.pickedLast = null;
      } else {
         HudOverlayScreen.DraggableModule choice = under.get(0);
         this.cycleTo = null;
         if (this.selected != null && under.contains(this.selected)) {
            if (this.pickedLast == this.selected && !this.pickedMoved && Math.abs(mouseX - this.pickedX) < 3.0 && Math.abs(mouseY - this.pickedY) < 3.0) {
               this.cycleTo = under.get((under.indexOf(this.selected) + 1) % under.size());
            }

            choice = this.selected;
         }

         this.pickedLast = choice;
         this.pickedX = mouseX;
         this.pickedY = mouseY;
         this.pickedMoved = false;
         this.editor.input.selection.select(choice.module);
         this.syncSelected();
      }
   }

   private boolean pressButton(int which, double mouseX, double mouseY) {
      HudOverlayScreen.DraggableModule behind = this.selected != null && HudControls.contains(this.selected.module.getHudBounds(), mouseX, mouseY)
         ? this.selected
         : this.itemAt(mouseX, mouseY);
      if (behind == null) {
         return this.clickButton(which);
      }

      this.heldButton = which;
      this.heldItem = behind;
      this.heldX = mouseX;
      this.heldY = mouseY;
      return true;
   }

   private boolean acts(int which) {
      return which != 10 && which != 12 && which != 11 ? which == 0 : this.toolUsable(which);
   }

   private boolean clickButton(int which) {
      if (this.acts(which)) {
         MenuShell.click();
      }

      if (which == 10) {
         this.undo();
         return true;
      }

      if (which == 12) {
         this.redo();
         return true;
      }

      if (which == 11) {
         this.askReset(!this.resetAsking);
         return true;
      }

      if (which == 0) {
         this.backToMenu();
      }

      return true;
   }

   private void confirmReset() {
      this.askReset(false);
      this.resetLayout();
      this.toast("Layout reset");
   }

   private boolean controlAt(double mouseX, double mouseY) {
      if (this.selected != null && !this.configPanelOpen && this.editor.input.selection.size() == 1) {
         int[][] chips = this.chips(this.selected, this.selected.module.getHudBounds());
         return chips[0][2] > 0 && HudControls.contains(chips[0], mouseX, mouseY) || HudControls.contains(chips[1], mouseX, mouseY);
      } else {
         return false;
      }
   }

   private boolean onSelected(double mouseX, double mouseY) {
      if (this.selected == null) {
         return false;
      }

      int[] bounds = this.selected.module.getHudBounds();
      return HudControls.contains(bounds, mouseX, mouseY)
         || this.controlAt(mouseX, mouseY)
         || this.editor.input.selection.size() == 1 && HudControls.cornerAt(bounds, mouseX, mouseY, this.handleSize()) >= 0;
   }

   private int[] getEditBounds(HudOverlayScreen.DraggableModule dm) {
      dm.scale = dm.module.getHudScale();
      dm.x = dm.module.getHudX();
      dm.y = dm.module.getHudY();
      int[] bounds = dm.module.getHudBounds();
      dm.width = bounds[2];
      dm.height = bounds[3];
      dm.bounds = bounds;
      return bounds;
   }

   private boolean hasSettings(HudOverlayScreen.DraggableModule dm) {
      return !dm.module.getSettings().isEmpty();
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      double mouseX = DisplaySpace.mouseX(event.x());
      double mouseY = DisplaySpace.mouseY(event.y());
      int button = event.button();
      this.editor.layout();
      this.syncSelected();
      this.editorKeyUsed = true;
      this.heldButton = -1;
      this.heldItem = null;
      if (button == 3) {
         this.contextX = mouseX;
         this.contextY = mouseY;
      }

      boolean onHelp = this.editor.input.help.contains(mouseX, mouseY);
      boolean left = button == 1;
      if (this.resetAsking) {
         int[][] boxes = this.askBoxes;
         int askX = design(mouseX);
         int askY = design(mouseY);
         if (left && boxes != null && inBox(askX, askY, boxes[1])) {
            MenuShell.click();
            this.confirmReset();
            return true;
         }

         boolean cancel = left && boxes != null && inBox(askX, askY, boxes[2]);
         if (!cancel && this.overAsk(mouseX, mouseY)) {
            return true;
         }

         this.askReset(false);
         if (cancel || left && this.barButtonAt(mouseX, mouseY) == 11) {
            MenuShell.click();
            return true;
         }
      }

      if (onHelp) {
         int[] help = this.editor.input.help.geometry();
         if (left && mouseX >= help[0] && mouseX < help[0] + help[2] && mouseY >= help[1] && mouseY < help[1] + help[2]) {
            MenuShell.click();
         }

         return this.editor.input.click(mouseX, mouseY, HudEditorSupport.mouseButton(button));
      } else if (this.configPanelOpen && this.configTarget != null) {
         if (this.insideConfigPanel(mouseX, mouseY)) {
            return this.handleConfigPanelClick(mouseY);
         }

         this.configPanelOpen = false;
         return true;
      } else {
         if (button == 1 && this.selected != null && this.editor.input.selection.size() == 1) {
            int[] bounds = this.getEditBounds(this.selected);
            int[][] chips = this.chips(this.selected, bounds);
            if (chips[0][2] > 0 && HudControls.contains(chips[0], mouseX, mouseY)) {
               MenuShell.click();
               Minecraft.getInstance().gui.setScreen(new ModuleConfigScreen(this.selected.module, this));
               return true;
            }

            if (HudControls.contains(chips[1], mouseX, mouseY)) {
               MenuShell.click();
               this.hide(this.selected);
               return true;
            }

            int corner = HudControls.cornerAt(bounds, mouseX, mouseY, this.handleSize());
            if (corner >= 0) {
               this.resizing = this.selected;
               this.resizeGesture = new HudResize(this.selected.module, corner, mouseX, mouseY);
               return true;
            }
         }

         if (left && !this.onSelected(mouseX, mouseY)) {
            int which = this.barButtonAt(mouseX, mouseY);
            if (which >= 0) {
               return this.pressButton(which, mouseX, mouseY);
            }
         }

         if (button == 1) {
            this.pick(mouseX, mouseY);
         }

         if (this.editor.input.click(mouseX, mouseY, HudEditorSupport.mouseButton(button))) {
            return true;
         } else {
            this.syncSelected();
            if (button == 1 && this.selected != null && HudControls.contains(this.getEditBounds(this.selected), mouseX, mouseY)) {
               this.flush();
               this.dragging = this.selected;
               this.dragMoved = false;
               this.dragOffsetX = (int)mouseX - this.selected.x;
               this.dragOffsetY = (int)mouseY - this.selected.y;
               return true;
            } else {
               return super.mouseClicked(event, bl);
            }
         }
      }
   }

   private boolean handleConfigPanelClick(double mouseY) {
      if (this.configTarget == null) {
         return false;
      }

      int offset = (int)Math.floor((mouseY - this.configPanelY()) / this.ui()) - 48;
      int index = offset < 0 ? -1 : offset / 36;
      if (index >= 0 && index < CONFIG_ACTIONS.length) {
         MenuShell.click();
         Module module = this.configTarget.module;
         if (index == 3) {
            Minecraft.getInstance().gui.setScreen(new ModuleConfigScreen(module, this));
            return true;
         }

         int[] bounds = module.getHudBounds();
         if (index == 0) {
            module.resetHudPlacement();
         } else if (index == 1) {
            module.setHudPosition(module.getHudX() + (this.screenWidth() - bounds[2]) / 2 - bounds[0], module.getHudY());
         } else {
            module.setHudPosition(module.getHudX(), module.getHudY() + (this.screenHeight() - bounds[3]) / 2 - bounds[1]);
         }

         HudStack.touch();
         this.glide(this.configTarget, bounds);
         this.markDirty();
         this.flush();
         return true;
      } else {
         return true;
      }
   }

   private void glide(HudOverlayScreen.DraggableModule dm, int[] from) {
      dm.glideFrom = from;
      dm.glidePending = true;
      dm.bounds = null;
   }

   private void hide(HudOverlayScreen.DraggableModule dm) {
      if (!dm.module.setHudPieceShown(false)) {
         dm.module.setEnabled(false);
      }

      this.draggables.remove(dm);
      this.moduleList.remove(dm.module);
      this.editor.input.selection.clear();
      this.selected = null;
      if (this.configTarget == dm) {
         this.configTarget = null;
         this.configPanelOpen = false;
      }

      HudStack.touch();
      this.markDirty();
      this.flush();
      this.toast(dm.module.getHudPieceName() + " hidden");
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      int button = event.button();
      if (button == 1 && this.heldButton >= 0) {
         int which = this.heldButton;
         this.heldButton = -1;
         this.heldItem = null;
         return this.clickButton(which);
      }

      if (this.editor.input.release(HudEditorSupport.mouseButton(button))) {
         HudPosition target = this.editor.input.takeContextTarget();
         if (target != null) {
            HudOverlayScreen.DraggableModule under = this.itemAt(this.contextX, this.contextY);
            this.configTarget = under != null ? under : this.draggables.stream().filter(dm -> dm.module == target).findFirst().orElse(null);
            if (this.configTarget != null) {
               this.editor.input.selection.select(this.configTarget.module);
            }

            this.configPanelOpen = this.configTarget != null;
         }

         this.flush();
         return true;
      } else {
         if (button == 1) {
            if (this.resizing != null) {
               this.resizing = null;
               this.resizeGesture = null;
               this.flush();
               return true;
            }

            if (this.dragging != null) {
               if (!this.dragMoved && !this.pickedMoved && this.cycleTo != null && this.cycleTo != this.selected) {
                  this.pickedLast = this.cycleTo;
                  this.editor.input.selection.select(this.cycleTo.module);
                  this.syncSelected();
               }

               this.cycleTo = null;
               this.dragging = null;
               this.dragMoved = false;
               this.activeGuidesX.clear();
               this.activeGuidesY.clear();
               this.flush();
               return true;
            }
         }

         return super.mouseReleased(event);
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      double mouseX = DisplaySpace.mouseX(event.x());
      double mouseY = DisplaySpace.mouseY(event.y());
      this.editorKeyUsed = true;
      if (this.heldButton >= 0) {
         if (Math.abs(mouseX - this.heldX) < 3.0 && Math.abs(mouseY - this.heldY) < 3.0) {
            return true;
         }

         HudOverlayScreen.DraggableModule item = this.heldItem;
         this.heldButton = -1;
         this.heldItem = null;
         if (item == null || !this.draggables.contains(item)) {
            return true;
         }

         this.editor.input.selection.select(item.module);
         this.syncSelected();
         this.getEditBounds(item);
         this.dragging = item;
         this.dragMoved = false;
         this.dragOffsetX = (int)this.heldX - item.x;
         this.dragOffsetY = (int)this.heldY - item.y;
      }

      if (this.editor.input.drag(mouseX, mouseY)) {
         return true;
      }

      if (this.resizing != null) {
         this.resizeGesture.drag(mouseX, mouseY, this.screenWidth(), this.screenHeight());
         HudStack.touch();
         this.getEditBounds(this.resizing);
         this.markDirty();
         this.toastSize(this.resizing.module);
         return true;
      }

      if (this.dragging != null) {
         int newX = (int)mouseX - this.dragOffsetX;
         int newY = (int)mouseY - this.dragOffsetY;
         if (!this.dragMoved && Math.abs(newX - this.dragging.x) < 3 && Math.abs(newY - this.dragging.y) < 3) {
            return true;
         }

         this.dragMoved = true;
         this.pickedMoved = true;
         boolean free = this.isShiftKeyDown();
         HudAlignment.move(
            this.dragging.module,
            newX,
            newY,
            this.moduleList,
            this.screenWidth(),
            this.screenHeight(),
            DisplaySpace.pixelScale(),
            !free && this.showGuides,
            this.activeGuidesX,
            this.activeGuidesY,
            !free && this.snapToGrid ? this.gridSize : 0,
            8,
            11
         );
         this.getEditBounds(this.dragging);
         this.markDirty();
         return true;
      } else {
         return super.mouseDragged(event, deltaX, deltaY);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizAmount, double vertAmount) {
      double x = DisplaySpace.mouseX(mouseX);
      double y = DisplaySpace.mouseY(mouseY);
      this.editorKeyUsed = true;
      if (this.isShiftKeyDown() && !this.editor.input.help.contains(x, y)) {
         this.gridSize = vertAmount > 0.0 ? Math.min(50, this.gridSize + 5) : Math.max(5, this.gridSize - 5);
         ClientPreferences.set("snap_distance", this.gridSize);
         this.savePreferencesSoon();
         this.toast("Grid " + this.gridSize + " px");
         return true;
      }

      if (!this.editor.input.help.contains(x, y) && !this.configPanelOpen) {
         this.syncSelected();
         if (this.selected != null && this.editor.input.selection.size() == 1 && this.dragging == null && this.resizing == null && vertAmount != 0.0) {
            long now = System.nanoTime();
            boolean over = HudControls.contains(this.selected.module.getHudBounds(), x, y);
            if (over || this.selected == this.wheelItem && now - this.wheelAt < 500000000L) {
               this.wheelItem = this.selected;
               this.wheelAt = now;
               float current = this.selected.module.getHudScale();
               float scale = (float)(current * Math.pow(1.1, vertAmount));
               this.resizeSelectedTo(Math.max(Math.min(0.5F, current), Math.min(Math.max(10.0F, current), scale)));
               return true;
            } else {
               return super.mouseScrolled(mouseX, mouseY, horizAmount, vertAmount);
            }
         } else {
            return super.mouseScrolled(mouseX, mouseY, horizAmount, vertAmount);
         }
      } else {
         return true;
      }
   }

   private static boolean isModifierKey(int keyCode) {
      return keyCode == 225 || keyCode == 229 || keyCode == 224 || keyCode == 228 || keyCode == 226 || keyCode == 230;
   }

   private static boolean isEditorKey(KeyEvent event) {
      try {
         KeybindManager keys = KeybindManager.getInstance();
         KeyMapping[] shortcuts = keys == null ? null : keys.clientShortcuts();
         return shortcuts != null && shortcuts.length > 0 && shortcuts[0] != null && shortcuts[0].matches(event);
      } catch (RuntimeException e) {
         return false;
      }
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int letter = event.shortcutKey();
      boolean control = (event.modifiers() & 192) != 0;
      boolean editorKey = isEditorKey(event);
      if (editorKey && this.openedByHeldKey) {
         return true;
      }

      if (!editorKey) {
         this.editorKeyUsed = true;
      }

      if (this.resetAsking) {
         if (keyCode == 40 || keyCode == 88) {
            MenuShell.click();
            this.confirmReset();
            return true;
         }

         if (keyCode == 41) {
            this.askReset(false);
            return true;
         }
      }

      if (!control || letter != 122 && letter != 121) {
         if (this.editor.key(keyCode, event.modifiers())) {
            HudStack.touch();
            this.syncSelected();
            if (keyCode == 44 && this.selected != null) {
               this.sizeTag(this.selected.module, "Size reset");
            }

            return true;
         } else {
            if (keyCode == 41) {
               this.onClose();
               return true;
            }

            if (editorKey && !isModifierKey(keyCode)) {
               this.backToMenu();
               return true;
            }

            if (editorKey) {
               if (!this.editorKeyHeld) {
                  this.editorKeyHeld = true;
                  this.editorKeyUsed = this.dragging != null || this.resizing != null || this.heldButton >= 0 || this.editor.input.selection.isSelecting();
               }

               return true;
            } else if (letter == 115 && !control) {
               if (this.snapKeyHeld != keyCode) {
                  this.snapKeyHeld = keyCode;
                  this.toggleSnap();
               }

               return true;
            } else if (letter == 97 && !control) {
               if (this.guidesKeyHeld != keyCode) {
                  this.guidesKeyHeld = keyCode;
                  this.toggleGuides();
               }

               return true;
            } else {
               this.syncSelected();
               if ((keyCode == 46 || keyCode == 87) && this.selected != null) {
                  boolean fast = keyCode == 87 && this.isShiftKeyDown();
                  this.resizeSelected(fast ? 0.5F : 0.1F);
                  return true;
               } else if ((keyCode == 45 || keyCode == InputConstants.getKey("key.keyboard.keypad.subtract").getValue()) && this.selected != null) {
                  boolean fast = keyCode != 45 && this.isShiftKeyDown();
                  this.resizeSelected(-(fast ? 0.5F : 0.1F));
                  return true;
               } else if ((keyCode == 39 || keyCode == 98) && this.selected != null) {
                  this.selected.module.resetHudScale();
                  HudStack.touch();
                  this.getEditBounds(this.selected);
                  this.markDirty();
                  this.sizeTag(this.selected.module, "Size reset");
                  return true;
               } else {
                  return super.keyPressed(event);
               }
            }
         }
      } else {
         if (letter != 121 && (event.modifiers() & 3) == 0) {
            this.undo();
         } else {
            this.redo();
         }

         return true;
      }
   }

   private void resizeSelected(float change) {
      this.resizeSelectedTo(Math.max(0.5F, Math.min(10.0F, this.selected.module.getHudScale() + change)));
   }

   private void resizeSelectedTo(float scale) {
      this.selected.module.resizeHud(scale, this.screenWidth(), this.screenHeight());
      HudStack.touch();
      this.getEditBounds(this.selected);
      this.markDirty();
      this.toastSize(this.selected.module);
   }

   public boolean keyReleased(KeyEvent event) {
      if (event.key() == this.snapKeyHeld) {
         this.snapKeyHeld = 0;
      }

      if (event.key() == this.guidesKeyHeld) {
         this.guidesKeyHeld = 0;
      }

      if (this.openedByHeldKey && isEditorKey(event)) {
         this.openedByHeldKey = false;
         return true;
      }

      if (this.editorKeyHeld && isEditorKey(event)) {
         this.editorKeyHeld = false;
         if (!this.editorKeyUsed) {
            this.backToMenu();
            return true;
         }
      }

      if (this.dragging == null && this.resizing == null) {
         this.flush();
      }

      return super.keyReleased(event);
   }

   private void markDirty() {
      this.dirty = true;
      this.dirtyAt = System.nanoTime();
   }

   private void flush() {
      this.commit();
      if (this.dirty) {
         this.dirty = false;
         this.written = this.committed;
         CubeOnClientMod.getInstance().getModuleManager().requestSave();
      }
   }

   private HudOverlayScreen.Snapshot snapshot() {
      HudOverlayScreen.Snapshot result = new HudOverlayScreen.Snapshot(this.undoItems.size());

      for (int i = 0; i < this.undoItems.size(); i++) {
         result.places[i] = this.undoItems.get(i).saveHudState();
         result.enabled[i] = this.undoItems.get(i).isEnabled();
         result.shown[i] = this.undoItems.get(i).isHudPieceShown();
      }

      return result;
   }

   private void commit() {
      HudOverlayScreen.Snapshot now = this.snapshot();
      if (this.committed != null && !now.same(this.committed)) {
         this.undoSteps.push(this.committed);

         while (this.undoSteps.size() > 20) {
            this.undoSteps.removeLast();
         }

         this.redoSteps.clear();
      }

      this.committed = now;
   }

   private void undo() {
      this.commit();
      if (this.undoSteps.isEmpty()) {
         this.toast("Nothing to undo");
      } else {
         this.redoSteps.push(this.committed);
         this.committed = this.undoSteps.pop();
         this.restore(this.committed);
      }
   }

   private void redo() {
      this.commit();
      if (this.redoSteps.isEmpty()) {
         this.toast("Nothing to redo");
      } else {
         this.undoSteps.push(this.committed);
         this.committed = this.redoSteps.pop();
         this.restore(this.committed);
      }
   }

   private void restore(HudOverlayScreen.Snapshot state) {
      for (HudOverlayScreen.DraggableModule dm : this.draggables) {
         dm.glideFrom = dm.module.getHudBounds();
      }

      for (int i = 0; i < this.undoItems.size() && i < state.places.length; i++) {
         Module module = this.undoItems.get(i);
         if (module.isEnabled() != state.enabled[i]) {
            module.setEnabled(state.enabled[i]);
         }

         if (module.isHudPieceShown() != state.shown[i]) {
            module.setHudPieceShown(state.shown[i]);
         }

         module.restoreHudState(state.places[i]);
      }

      this.draggables.removeIf(dmx -> !dmx.module.isHudPieceOn());

      for (Module module : this.undoItems) {
         if (module.isHudPieceOn() && this.draggables.stream().noneMatch(dmx -> dmx.module == module)) {
            this.draggables.add(new HudOverlayScreen.DraggableModule(module));
         }
      }

      this.moduleList.clear();

      for (HudOverlayScreen.DraggableModule dm : this.draggables) {
         this.moduleList.add(dm.module);
         dm.bounds = null;
         dm.glidePending = dm.glideFrom != null;
      }

      this.dragging = this.resizing = null;
      this.resizeGesture = null;
      this.heldButton = -1;
      this.heldItem = this.pickedLast = this.wheelItem = null;
      this.configPanelOpen = false;
      this.editor.layout();
      this.syncSelected();
      HudStack.touch();
      this.dirty = false;
      this.written = state;
      CubeOnClientMod.getInstance().getModuleManager().requestSave();
   }

   public void removed() {
      ModuleManager manager = CubeOnClientMod.getInstance().getModuleManager();
      if (this.preferencesWaiting) {
         this.preferencesWaiting = false;
         manager.flushSave();
      }

      this.commit();
      if (this.dirty || this.written == null || !this.committed.same(this.written)) {
         manager.requestSave();
      }

      this.dirty = false;
      this.written = null;
      if (!Minecraft.getInstance().isRunning()) {
         manager.flushSave();
      }

      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static class DraggableModule {
      final HudEditorLabel label = new HudEditorLabel();
      final HudOverlayScreen.Fade highlight = new HudOverlayScreen.Fade(100, 100, false);
      final HudOverlayScreen.Fade handles = new HudOverlayScreen.Fade(100, 100, false);
      boolean highlightSelected;
      Module module;
      int x;
      int y;
      int width;
      int height;
      float scale;
      int[] bounds;
      int[] glideFrom;
      boolean glidePending;
      int glideX;
      int glideY;
      long glideAt;

      DraggableModule(Module module) {
         this.module = module;
         this.x = module.getHudX();
         this.y = module.getHudY();
         this.scale = module.getHudScale();
      }
   }

   private static final class Fade {
      private final float inSeconds;
      private final float outSeconds;
      private float value;
      private long at;

      Fade(int inMillis, int outMillis, boolean on) {
         this.inSeconds = inMillis / 1000.0F;
         this.outSeconds = outMillis / 1000.0F;
         this.value = on ? 1.0F : 0.0F;
      }

      float get(boolean on) {
         long now = System.nanoTime();
         float seconds = this.at == 0L ? 0.0F : Math.min(0.25F, (float)(now - this.at) / 1.0E9F);
         this.at = now;
         this.value = on ? Math.min(1.0F, this.value + seconds / this.inSeconds) : Math.max(0.0F, this.value - seconds / this.outSeconds);
         return this.value;
      }
   }

   private static final class Snapshot {
      final HudPosition.Saved[] places;
      final boolean[] enabled;
      final boolean[] shown;

      Snapshot(int size) {
         this.places = new HudPosition.Saved[size];
         this.enabled = new boolean[size];
         this.shown = new boolean[size];
      }

      boolean same(HudOverlayScreen.Snapshot other) {
         if (other.places.length != this.places.length) {
            return false;
         }

         for (int i = 0; i < this.places.length; i++) {
            if (this.enabled[i] != other.enabled[i] || this.shown[i] != other.shown[i] || !this.places[i].same(other.places[i])) {
               return false;
            }
         }

         return true;
      }
   }
}
