package net.cubeonclient.hud.gui.screens;

import com.mojang.blaze3d.platform.InputConstants;
import java.awt.Color;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.FxDialog;
import net.cubeonclient.hud.gui.FxField;
import net.cubeonclient.hud.gui.FxRows;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.Motion;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class WaypointsScreen extends Screen {
   private static final int PANEL_W = 1000;
   private static final int PANEL_H = 680;
   private static final int PANEL_FILL = Fx.alpha(Fx.PANEL, 240);
   private static final int PAD = 22;
   private static final int LEFT_W = 440;
   private static final int ROW_H = 56;
   private static final int ROW_GAP = 8;
   private static final String[] DIMENSIONS = new String[]{"overworld", "the_nether", "the_end"};
   private static final String[] DIMENSION_NAMES = new String[]{"Overworld", "Nether", "End", "Other"};
   private final WaypointsModule module;
   private FxRows.Section editor = new FxRows.Section("New waypoint");
   private final FxField other = new FxField(64);
   private final Motion.Scroll editorScroll = new Motion.Scroll();
   private final Motion.Scroll listScroll = new Motion.Scroll();
   private final MenuShell.Pop pop = new MenuShell.Pop();
   private boolean leaving;
   private boolean ownKeyReleased;
   private FxDialog dialog;
   private String selectedId;
   private String name = "";
   private String x = "0";
   private String y = "0";
   private String z = "0";
   private String dimension = "overworld";
   private boolean otherDimension;
   private int color = Fx.GREEN;
   private String style = "block";
   private String error = "";
   private final BlockPos aimed;
   private int hintCode = Integer.MIN_VALUE;
   private String hint = "";
   private List<WaypointsModule.Waypoint> here = List.of();
   private int hereAt = -1;
   private String hereWorld;
   private String where;
   private int whereFor;
   private static final double FARTHEST = 3.0E7;

   public WaypointsScreen(WaypointsModule module, WaypointsModule.Waypoint waypoint) {
      this(module);
      this.edit(waypoint);
   }

   public WaypointsScreen(WaypointsModule module) {
      super(Component.literal("Waypoints"));
      this.module = module;
      this.aimed = module.aimedBlock();
      this.other.onChange(value -> this.dimension = value);
      this.useCurrentPosition();
      this.rebuildEditor();
      int own = KeybindManager.keyOf(module);
      this.ownKeyReleased = own <= 0 || own >= 512 || !InputConstants.isKeyDown(own);
   }

   public float shown() {
      return this.pop.fade();
   }

   private boolean closing() {
      return this.pop.closing();
   }

   private void rebuildEditor() {
      this.editor.blur();
      this.editor = new FxRows.Section(this.selectedId == null ? "New waypoint" : "Edit waypoint");
      this.editor.add(new FxRows.TextRow("Name", () -> this.name, value -> this.name = value).keyed("waypoint-name"));
      this.editor.add(new FxRows.TextRow("X", () -> this.x, value -> this.x = value).keyed("waypoint-x"));
      this.editor.add(new FxRows.TextRow("Y", () -> this.y, value -> this.y = value).keyed("waypoint-y"));
      this.editor.add(new FxRows.TextRow("Z", () -> this.z, value -> this.z = value).keyed("waypoint-z"));
      this.editor
         .add(
            new FxRows.ColorRow("Color", () -> new Color(this.color | 0xFF000000, true), value -> this.color = value.getRGB() | 0xFF000000)
               .solid()
               .keyed("waypoint-color")
         );
      this.editor
         .add(
            new FxRows.ModeRow(
                  "Marker",
                  WaypointsModule.MARKERS,
                  () -> "label".equals(this.style) ? "Label only" : "Outline",
                  value -> this.style = "Label only".equals(value) ? "label" : "block"
               )
               .keyed("waypoint-marker")
         );
   }

   private void useCurrentPosition() {
      this.selectedId = null;
      this.name = "";
      if (this.minecraft.player != null) {
         this.setPosition(this.minecraft.player.blockPosition());
         this.setDimension(this.module.currentDimension());
      }

      this.color = this.module.nextColor();
      this.style = this.module.defaultStyle();
      this.error = "";
   }

   private void setPosition(BlockPos block) {
      this.x = String.valueOf(block.getX());
      this.y = String.valueOf(block.getY());
      this.z = String.valueOf(block.getZ());
   }

   private String hint() {
      int code = this.module.placeKeyCode();
      if (code != this.hintCode) {
         this.hintCode = code;
         String key = code == 0 ? "" : FxRows.KeyRow.keyName(code, 0);
         this.hint = key.isEmpty()
            ? "Each waypoint sits on a block. They save by themselves."
            : "Press " + key + " to mark a block; press again to edit. Delete from this list.";
      }

      return this.hint;
   }

   private void setDimension(String value) {
      this.dimension = value == null ? "" : value;
      this.otherDimension = dimensionIndex(this.dimension) == 3;
      this.other.set(this.otherDimension ? this.dimension : "");
   }

   private static int dimensionIndex(String value) {
      String path = value == null ? "" : value.toLowerCase(Locale.ROOT).replace("minecraft:", "");

      for (int i = 0; i < DIMENSIONS.length; i++) {
         if (DIMENSIONS[i].equals(path)) {
            return i;
         }
      }

      return 3;
   }

   private static String dimensionName(String value) {
      int index = dimensionIndex(value);
      return index < 3 ? DIMENSION_NAMES[index] : value;
   }

   private static String editCoordinate(double value) {
      double block = Math.floor(value);
      return !Double.isFinite(block) ? "0" : BigDecimal.valueOf(block).setScale(0, RoundingMode.FLOOR).toPlainString();
   }

   private static int panelX(Fx.Canvas c) {
      return (c.w - 1000) / 2;
   }

   private static int panelY(Fx.Canvas c) {
      return (c.h - 680) / 2;
   }

   private static int bodyY(Fx.Canvas c) {
      return panelY(c) + 22 + 56 + 22;
   }

   private static int bodyH() {
      return 558;
   }

   private static int leftX(Fx.Canvas c) {
      return panelX(c) + 22;
   }

   private static int rightX(Fx.Canvas c) {
      return leftX(c) + 440 + 22;
   }

   private static int rightW() {
      return 494;
   }

   private static int closeX(Fx.Canvas c) {
      return panelX(c) + 1000 - 22 - 56;
   }

   private int dimensionY(Fx.Canvas c) {
      return bodyY(c) + this.editor.height() + 16;
   }

   private static int dimensionButtonW() {
      return 104;
   }

   private int actionsY(Fx.Canvas c) {
      return this.dimensionY(c) + 26 + 40 + (this.otherDimension ? 48 : 0) + 18;
   }

   private int editRowH() {
      return this.selectedId == null ? 0 : 50;
   }

   private float editorMax(Fx.Canvas c) {
      int bottom = this.actionsY(c) + 46 + 10 + 40 + this.editRowH() + (this.error.isEmpty() ? 0 : 30);
      return Math.max(0, bottom - bodyY(c) - bodyH());
   }

   private static int listY(Fx.Canvas c) {
      return bodyY(c) + 26;
   }

   private static int listH() {
      return bodyH() - 26;
   }

   private List<WaypointsModule.Waypoint> here() {
      int changes = this.module.changes();
      String current = this.module.currentWorld();
      if (changes != this.hereAt || !current.equals(this.hereWorld)) {
         this.hereWorld = current;
         this.where = null;
         this.here = this.module.getManagedWaypoints();
         this.hereAt = changes;
      }

      return this.here;
   }

   private float listMax() {
      int count = this.here().size();
      int total = count * 56 + Math.max(0, count - 1) * 8;
      return Math.max(0, total - listH());
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      MenuShell.backdrop(graphics);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Fx.Canvas c = Fx.begin(g, mouseX, mouseY);
      MenuShell.dialogOpen(this.dialog != null);
      this.pop.begin(g, c);
      if (this.pop.gone()) {
         this.leave();
      }

      int px = panelX(c);
      int py = panelY(c);
      Fx.shadow(g, px, py, 1000, 680, 20);
      Fx.box(g, px, py, 1000, 680, 20, PANEL_FILL, Fx.CARD_BORDER);
      this.pop.onSurface(0.9411765F);
      int barY = py + 22;
      MenuShell.drawTitle(g, px + 22, barY, closeX(c) - 12 - px - 22, null, "Waypoints", this.hint());
      MenuShell.drawIconButton(g, c, closeX(c), barY, "\ue5cd");
      boolean live = this.dialog == null && !this.closing();
      this.drawEditor(g, c, live);
      this.drawList(g, c, live);
      if (this.dialog != null) {
         this.dialog.draw(g, c, px, py, 1000, 680, 20);
         if (this.dialog.done()) {
            this.dialog = null;
         }
      }

      this.pop.end();
      Fx.end(g);
   }

   private void leave() {
      if (!this.leaving) {
         this.leaving = true;

         try {
            this.minecraft.schedule(() -> {
               this.leaving = false;
               if (this.pop.gone() && this.minecraft.gui.screen() == this) {
                  this.minecraft.gui.setScreen(null);
               }
            });
         } catch (RuntimeException notNow) {
            this.leaving = false;
         }
      }
   }

   private void drawEditor(GuiGraphicsExtractor g, Fx.Canvas c, boolean live) {
      int lx = leftX(c);
      int top = bodyY(c);
      float max = this.editorMax(c);
      float scrolled = this.editorScroll.update(max);
      boolean inside = live && Fx.in(c.mx, c.my, lx, top, 440, bodyH());
      int mx = inside ? c.mx : -1000;
      int my = c.my + Math.round(scrolled);
      Fx.clip(g, lx, top, 440, bodyH());
      Fx.scrollBegin(g, scrolled);
      this.editor.draw(g, lx, top, 440, mx, my);
      int dy = this.dimensionY(c);
      Fx.text(g, "Dimension", lx + 4, dy + 8, 16.0F, true, -1);
      int bw = dimensionButtonW();
      int picked = this.otherDimension ? 3 : dimensionIndex(this.dimension);

      for (int i = 0; i < 4; i++) {
         int bx = lx + i * (bw + 8);
         boolean on = i == picked;
         boolean hover = Fx.in(mx, my, bx, dy + 26, bw, 40);
         float lit = Fx.anim("waypoint-dimension:" + i, on, 160);
         if (lit < 0.995F) {
            Fx.chip(g, bx, dy + 26, bw, 40, 10, hover);
         }

         MenuShell.drawRailBox(g, bx, dy + 26, bw, 40, 10, lit);
         if (hover && Motion.down()) {
            Fx.press(g, bx, dy + 26, bw, 40, 10);
         }

         Fx.textCentered(g, DIMENSION_NAMES[i], bx + bw / 2.0F, dy + 46, 14.0F, false, Fx.mix(-4671304, -1, lit));
      }

      if (this.otherDimension) {
         this.other.draw(g, lx, dy + 26 + 48, 440, 40, "For example minecraft:the_nether", Fx.in(mx, my, lx, dy + 26 + 48, 440, 40), 14.0F);
      }

      int ay = this.actionsY(c);
      MenuShell.drawAccentButton(g, lx, ay, 440, 46, 12, this.selectedId == null ? "Add waypoint" : "Save changes", Fx.in(mx, my, lx, ay, 440, 46));
      int half = 215;
      int secondX = lx + half + 10;
      drawGrey(g, lx, ay + 56, half, 40, "Use my position", Fx.in(mx, my, lx, ay + 56, half, 40), "waypoint-here", true);
      drawGrey(g, secondX, ay + 56, half, 40, "Use the block I'm looking at", Fx.in(mx, my, secondX, ay + 56, half, 40), "waypoint-aimed", this.aimed != null);
      if (this.selectedId != null) {
         drawGrey(g, lx, ay + 106, half, 40, "Share in chat", Fx.in(mx, my, lx, ay + 106, half, 40), "waypoint-share", true);
         drawGrey(g, secondX, ay + 106, half, 40, "Cancel", Fx.in(mx, my, secondX, ay + 106, half, 40), "waypoint-cancel", true);
      }

      if (!this.error.isEmpty()) {
         Fx.text(g, Fx.fit(this.error, 432, 14.0F, false), lx + 4, ay + 56 + 40 + this.editRowH() + 16, 14.0F, false, -30080);
      }

      Fx.scrollEnd(g);
      Fx.unclip(g);
   }

   private static void drawGrey(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover, Object key, boolean live) {
      float t = MenuShell.plateLook(g, x, y, w, h, 10, key, hover && live);
      Fx.textCentered(g, Fx.fit(label, w - 16, 14.0F, false), x + w / 2.0F, y + h / 2.0F, 14.0F, false, live ? Fx.mix(-2829100, -1, t) : -6643544);
   }

   private void drawList(GuiGraphicsExtractor g, Fx.Canvas c, boolean live) {
      List<WaypointsModule.Waypoint> waypoints = this.here();
      int rx = rightX(c);
      int rw = rightW();
      int headY = bodyY(c);
      Fx.text(g, "Saved", rx + 4, headY + 8, 16.0F, true, -1);
      int countX = rx + 4 + Fx.textW("Saved", 16.0F, true) + 8;
      String count = String.valueOf(waypoints.size());
      Fx.textTabular(g, count, countX, headY + 9, 13.0F, false, -6643544);
      int whereX = countX + Fx.textW(count, 13.0F, false) + 10;
      int room = rx + rw - whereX;
      int cutFor = ((room * 31 + c.w) * 31 + c.h) * 31 + Float.floatToIntBits(c.scale);
      if (this.where == null || cutFor != this.whereFor) {
         this.where = Fx.fit("on " + this.module.currentWorldName(), room, 13.0F, false);
         this.whereFor = cutFor;
      }

      Fx.text(g, this.where, whereX, headY + 9, 13.0F, false, -6643544);
      int top = listY(c);
      int h = listH();
      if (waypoints.isEmpty()) {
         Fx.box(g, rx, top, rw, 84, 14, Fx.CARD, Fx.CARD_BORDER);
         Fx.text(g, "No waypoints here yet", rx + 16, top + 30, 15.0F, false, -2236963);
         Fx.text(g, "The first one you make shows up here.", rx + 16, top + 56, 13.0F, false, -6643544);
      } else {
         float max = this.listMax();
         float scrolled = this.listScroll.update(max);
         boolean inside = live && !this.listScroll.dragging() && Fx.in(c.mx, c.my, rx, top, rw, h);
         int mx = inside ? c.mx : -1000;
         int my = c.my + Math.round(scrolled);
         Fx.clip(g, rx, top, rw, h);
         Fx.scrollBegin(g, scrolled);

         for (int i = 0; i < waypoints.size(); i++) {
            WaypointsModule.Waypoint waypoint = waypoints.get(i);
            int rowY = top + i * 64;
            if (!(rowY + 56 - scrolled < top) && !(rowY - scrolled > top + h)) {
               boolean selected = this.selectedId != null && this.selectedId.equals(waypoint.id);
               int bx = rx + rw - 12 - 36;
               int toggleX = bx - 42 - 10 - 46;
               boolean overRow = Fx.in(mx, my, rx, rowY, rw, 56) && !overRowControls(mx, my, bx, rowY);
               Fx.box(g, rx, rowY, rw, 56, 12, overRow && !selected ? Fx.CARD_HOVER : Fx.CARD, selected ? Fx.PLATE_LINE_HOT : Fx.CARD_BORDER);
               Fx.round(g, rx + 12, rowY + 12, 6, 32, 3, waypoint.color | 0xFF000000);
               int textRoom = rw - 30 - 46 - 10 - 36 - 6 - 36 - 16;
               Fx.text(
                  g,
                  Fx.fit((this.module.isUnassigned(waypoint) ? "Unassigned: " : "") + waypoint.name, textRoom, 15.0F, false),
                  rx + 30,
                  rowY + 19,
                  15.0F,
                  false,
                  waypoint.enabled ? -1 : -6052957
               );
               String detail = waypoint.blockX() + ", " + waypoint.blockY() + ", " + waypoint.blockZ() + "  ·  " + dimensionName(waypoint.dimension);
               Fx.textTabular(
                  g,
                  Fx.fit(this.module.isUnassigned(waypoint) ? "Edit and save to assign here" : detail, textRoom, 13.0F, false),
                  rx + 30,
                  rowY + 39,
                  13.0F,
                  false,
                  -6643544
               );
               MenuShell.drawChipButton(g, bx, rowY + 10, 36, "\ue92e", Fx.in(mx, my, bx, rowY + 10, 36, 36), "waypoint-delete:" + waypoint.id);
               MenuShell.drawChipButton(g, bx - 42, rowY + 10, 36, "\ue8b8", Fx.in(mx, my, bx - 42, rowY + 10, 36, 36), "waypoint-edit:" + waypoint.id);
               Fx.toggle(g, toggleX, rowY + 15, waypoint.enabled, Fx.in(mx, my, toggleX, rowY + 15, 46, 26), "waypoint-on:" + waypoint.id);
            }
         }

         Fx.scrollEnd(g);
         Fx.unclip(g);
         this.listScroll.drawBar(g, rx + rw + 6, top, h, max, c.mx, c.my);
      }
   }

   private static boolean overRowControls(int mx, int my, int bx, int rowY) {
      return Fx.in(mx, my, bx, rowY + 10, 36, 36) || Fx.in(mx, my, bx - 42, rowY + 10, 36, 36) || Fx.in(mx, my, bx - 42 - 10 - 46 - 6, rowY + 8, 58, 40);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (this.closing()) {
         return true;
      }

      Fx.Canvas c = Fx.canvas(event.x(), event.y());
      int mx = c.mx;
      int my = c.my;
      int button = event.button();
      if (button == 1) {
         Motion.down(true);
      }

      if (this.dialog != null) {
         if (button == 1) {
            this.dialog.click(c);
         }

         return true;
      } else {
         int own = KeybindManager.keyOf(this.module);
         if (GameplayInput.isMouseCode(own) && button == -own - 1 && button != 1 && button != 3) {
            this.onClose();
            return true;
         }

         if (button == 1 && Fx.in(mx, my, closeX(c), panelY(c) + 22, 56, 56)) {
            MenuShell.click();
            this.onClose();
            return true;
         }

         int lx = leftX(c);
         boolean inEditor = Fx.in(mx, my, lx, bodyY(c), 440, bodyH());
         if (!inEditor) {
            this.editor.blur();
            this.other.focus(false);
            if (button != 1) {
               return true;
            }

            int rx = rightX(c);
            int rw = rightW();
            int top = listY(c);
            if (this.listScroll.pressBar(mx, my, rx + rw + 6, top, listH(), this.listMax())) {
               return true;
            }

            if (!Fx.in(mx, my, rx, top, rw, listH())) {
               return true;
            }

            int lmy = my + Math.round(this.listScroll.value());
            List<WaypointsModule.Waypoint> waypoints = this.module.getManagedWaypoints();

            for (int i = 0; i < waypoints.size(); i++) {
               int rowY = top + i * 64;
               if (Fx.in(mx, lmy, rx, rowY, rw, 56)) {
                  WaypointsModule.Waypoint waypoint = waypoints.get(i);
                  int bx = rx + rw - 12 - 36;
                  if (Fx.in(mx, lmy, bx, rowY + 10, 36, 36)) {
                     MenuShell.click();
                     this.askDelete(waypoint);
                  } else if (Fx.in(mx, lmy, bx - 42, rowY + 10, 36, 36)) {
                     MenuShell.click();
                     this.edit(waypoint);
                  } else if (Fx.in(mx, lmy, bx - 42 - 10 - 46 - 6, rowY + 8, 58, 40)) {
                     MenuShell.click();
                     this.module.setWaypointEnabled(waypoint.id, !waypoint.enabled);
                  } else if (!waypoint.id.equals(this.selectedId)) {
                     MenuShell.click();
                     this.edit(waypoint);
                  }

                  return true;
               }
            }

            return true;
         } else {
            int lmy = my + Math.round(this.editorScroll.value());
            boolean onOther = this.otherDimension && Fx.in(mx, lmy, lx, this.dimensionY(c) + 26 + 48, 440, 40);
            if (!onOther) {
               this.other.focus(false);
            }

            if (this.editor.click(mx, lmy, button)) {
               return true;
            }

            if (button != 1) {
               return true;
            }

            if (onOther) {
               this.other.focus(true);
               this.other.caretToEnd();
               return true;
            }

            int dy = this.dimensionY(c);
            int bw = dimensionButtonW();

            for (int i = 0; i < 4; i++) {
               if (Fx.in(mx, lmy, lx + i * (bw + 8), dy + 26, bw, 40)) {
                  MenuShell.click();
                  if (i < 3) {
                     this.setDimension(DIMENSIONS[i]);
                  } else {
                     this.otherDimension = true;
                     this.dimension = this.other.text();
                     this.other.focus(true);
                  }

                  return true;
               }
            }

            int ay = this.actionsY(c);
            int half = 215;
            int secondX = lx + half + 10;
            if (Fx.in(mx, lmy, lx, ay, 440, 46)) {
               MenuShell.click();
               this.saveEditor();
            } else if (Fx.in(mx, lmy, lx, ay + 56, half, 40)) {
               MenuShell.click();
               this.useMyPosition();
            } else if (this.aimed != null && Fx.in(mx, lmy, secondX, ay + 56, half, 40)) {
               MenuShell.click();
               this.useAimedBlock();
            } else if (this.selectedId != null && Fx.in(mx, lmy, lx, ay + 106, half, 40)) {
               MenuShell.click();
               this.share();
            } else if (this.selectedId != null && Fx.in(mx, lmy, secondX, ay + 106, half, 40)) {
               MenuShell.click();
               this.useCurrentPosition();
               this.rebuildEditor();
            }

            return true;
         }
      }
   }

   private void useMyPosition() {
      if (this.minecraft.player != null) {
         this.setPosition(this.minecraft.player.blockPosition());
         this.setDimension(this.module.currentDimension());
         this.error = "";
         this.editor.blur();
      }
   }

   private void useAimedBlock() {
      if (this.aimed != null) {
         this.setPosition(this.aimed);
         this.setDimension(this.module.currentDimension());
         this.error = "";
         this.editor.blur();
      }
   }

   private void share() {
      String id = this.selectedId;
      if (id != null && this.saveEditor()) {
         for (WaypointsModule.Waypoint waypoint : this.module.getWaypoints()) {
            if (waypoint.id.equals(id)) {
               this.minecraft.gui.setScreen(new ChatScreen(WaypointsModule.shareLine(waypoint), false));
               return;
            }
         }
      }
   }

   private void askDelete(WaypointsModule.Waypoint waypoint) {
      this.dialog = new FxDialog("Delete “" + waypoint.name + "”?", "The waypoint is removed for good.")
         .button("Cancel", 0, null)
         .button("Delete waypoint", 3, () -> {
            this.module.remove(waypoint.id);
            if (waypoint.id.equals(this.selectedId)) {
               this.useCurrentPosition();
               this.rebuildEditor();
            }
         });
   }

   private void edit(WaypointsModule.Waypoint waypoint) {
      this.selectedId = waypoint.id;
      this.name = waypoint.name;
      this.x = editCoordinate(waypoint.x);
      this.y = editCoordinate(waypoint.y);
      this.z = editCoordinate(waypoint.z);
      this.setDimension(waypoint.dimension);
      this.color = waypoint.color;
      this.style = waypoint.outlined() ? "block" : "label";
      this.error = "";
      this.rebuildEditor();
      this.editorScroll.to(0.0F);
   }

   private boolean saveEditor() {
      this.editor.blur();
      this.other.focus(false);
      String cleanName = WaypointsModule.cleanName(this.name);
      String cleanDimension = WaypointsModule.normalizeDimension(this.dimension);
      if (cleanDimension.isEmpty()) {
         this.error = "Type the dimension, for example minecraft:the_nether.";
         return false;
      }

      try {
         double parsedX = Double.parseDouble(this.x.trim().replace(',', '.'));
         double parsedY = Double.parseDouble(this.y.trim().replace(',', '.'));
         double parsedZ = Double.parseDouble(this.z.trim().replace(',', '.'));
         if (Double.isFinite(parsedX) && Double.isFinite(parsedY) && Double.isFinite(parsedZ)) {
            if (!(Math.abs(parsedX) > 3.0E7) && !(Math.abs(parsedY) > 3.0E7) && !(Math.abs(parsedZ) > 3.0E7)) {
               WaypointsModule.Waypoint old = null;
               if (this.selectedId != null) {
                  for (WaypointsModule.Waypoint value : this.module.getWaypoints()) {
                     if (value.id.equals(this.selectedId)) {
                        old = value;
                        break;
                     }
                  }
               }

               if (cleanName.isEmpty()) {
                  cleanName = old != null ? old.name : this.module.freshName();
               }

               double blockX = Math.floor(parsedX);
               double blockY = Math.floor(parsedY);
               double blockZ = Math.floor(parsedZ);
               WaypointsModule.Waypoint waypoint = old == null
                  ? this.module.create(cleanName, blockX, blockY, blockZ, cleanDimension, this.color)
                  : new WaypointsModule.Waypoint(old.id, cleanName, blockX, blockY, blockZ, cleanDimension, this.color, old.enabled);
               waypoint.style = this.style;
               this.module.upsert(waypoint);
               this.useCurrentPosition();
               this.rebuildEditor();
               return true;
            } else {
               this.error = "That place is outside the world.";
               return false;
            }
         } else {
            this.error = "X, Y and Z must be numbers.";
            return false;
         }
      } catch (NumberFormatException exception) {
         this.error = "X, Y and Z must be numbers.";
         return false;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.dialog == null && !this.closing()) {
         Fx.Canvas c = Fx.canvas(event.x(), event.y());
         if (this.listScroll.dragging()) {
            this.listScroll.dragBar(c.my, listY(c), listH(), this.listMax());
            return true;
         } else {
            this.editor.drag(c.mx, c.my + Math.round(this.editorScroll.value()));
            return true;
         }
      } else {
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      Motion.down(false);
      this.listScroll.release();
      this.editor.release();
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.dialog == null && !this.closing()) {
         Fx.Canvas c = Fx.canvas(mouseX, mouseY);
         if (c.mx < rightX(c)) {
            this.editorScroll.wheel(verticalAmount, this.editorMax(c));
         } else {
            this.listScroll.wheel(verticalAmount, this.listMax());
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.closing()) {
         return true;
      }

      if (this.dialog != null) {
         this.dialog.key(event);
         return true;
      }

      if (this.editor.capturesKeys()) {
         return this.editor.key(event);
      }

      int key = event.key();
      if (!this.other.focused()) {
         if (key == 41) {
            this.onClose();
            return true;
         } else if (key == KeybindManager.keyOf(this.module) && this.ownKeyReleased && GameplayInput.modifiersHeld(KeybindManager.modifiersOf(this.module))) {
            this.onClose();
            return true;
         } else {
            return super.keyPressed(event);
         }
      } else {
         if (key != 41 && key != 40 && key != 88) {
            this.other.key(event);
         } else {
            this.other.focus(false);
         }

         return true;
      }
   }

   public boolean keyReleased(KeyEvent event) {
      if (event.key() == KeybindManager.keyOf(this.module)) {
         this.ownKeyReleased = true;
      }

      return super.keyReleased(event);
   }

   public void tick() {
      if (this.pop.gone() && this.minecraft.gui.screen() == this) {
         this.minecraft.gui.setScreen(null);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.closing()) {
         return true;
      } else if (this.dialog != null) {
         this.dialog.typed(event.codepoint());
         return true;
      } else if (this.editor.typed(event.codepoint())) {
         return true;
      } else {
         return this.other.typed(event.codepoint()) ? true : super.charTyped(event);
      }
   }

   public void onClose() {
      if (!this.closing()) {
         this.editor.blur();
         this.other.focus(false);
         this.pop.close();
      }
   }

   public void removed() {
      this.editor.blur();
      this.other.focus(false);
      Motion.down(false);
      if (this.dialog != null) {
         this.dialog.close();
         this.dialog = null;
      }

      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }
}
