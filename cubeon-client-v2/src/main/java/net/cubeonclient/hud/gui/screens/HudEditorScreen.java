package net.cubeonclient.hud.gui.screens;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.HudEditorSupport;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.HudAlignment;
import net.cubeonclient.hud.layout.HudControls;
import net.cubeonclient.hud.layout.HudEditorLabel;
import net.cubeonclient.hud.layout.HudPosition;
import net.cubeonclient.hud.layout.HudResize;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.render.AnimationUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditorScreen extends Screen {
   private final List<HudEditorScreen.DraggableModule> draggables = new ArrayList<>();
   private final HudEditorSupport editor = new HudEditorSupport(() -> this.draggables.stream().map(dm -> dm.module).toList());
   private HudEditorScreen.DraggableModule dragging = null;
   private HudEditorScreen.DraggableModule selected = null;
   private HudEditorScreen.DraggableModule configTarget = null;
   private int dragOffsetX;
   private int dragOffsetY;
   private HudEditorScreen.DraggableModule resizing = null;
   private HudResize resizeGesture;
   private boolean gridEnabled = true;
   private boolean snapToGrid = ClientPreferences.snap();
   private boolean showGuides = ClientPreferences.guides();
   private int gridSize = ClientPreferences.snapDistance();
   private final Set<Integer> activeGuidesX = new HashSet<>();
   private final Set<Integer> activeGuidesY = new HashSet<>();
   private boolean configPanelOpen = false;
   private AnimationUtils.Animation configPanelAnimation;
   private static final int CONFIG_PANEL_WIDTH = 160;
   private boolean toolbarExpanded = true;
   private AnimationUtils.Animation toolbarAnimation;
   private static final int TOOLBAR_HEIGHT_COLLAPSED = 28;
   private static final int TOOLBAR_HEIGHT_EXPANDED = 66;
   private static final int NUDGE_AMOUNT = 1;
   private static final int NUDGE_AMOUNT_FAST = 10;
   private static final float SCALE_STEP = 0.1F;
   private static final float MIN_SCALE = 0.5F;
   private static final float MAX_SCALE = 10.0F;

   public HudEditorScreen() {
      super(Component.literal("HUD Editor"));
   }

   private int screenWidth() {
      return DisplaySpace.width();
   }

   private int screenHeight() {
      return DisplaySpace.height();
   }

   private boolean isShiftKeyDown() {
      return InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229);
   }

   protected void init() {
      this.snapToGrid = ClientPreferences.snap();
      this.showGuides = ClientPreferences.guides();
      this.gridSize = ClientPreferences.snapDistance();
      this.draggables.clear();
      this.editor.input.clear();
      this.editor.layout();
      this.dragging = this.resizing = this.selected = this.configTarget = null;
      this.resizeGesture = null;
      this.activeGuidesX.clear();
      this.activeGuidesY.clear();
      this.configPanelOpen = false;
      if (this.toolbarAnimation == null) {
         this.toolbarAnimation = new AnimationUtils.Animation(1.0F, 150L);
      }

      if (this.configPanelAnimation == null) {
         this.configPanelAnimation = new AnimationUtils.Animation(0.0F, 150L);
      }

      for (Module module : CubeOnClientMod.getInstance().getModuleManager().getModules()) {
         if (module.isEnabled() && module.isHudVisible()) {
            this.draggables.add(new HudEditorScreen.DraggableModule(module, module.getHudX(), module.getHudY()));
         }
      }
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      graphics.fill(0, 0, this.screenWidth(), this.screenHeight(), CubeOnUI.withAlpha(-16777216, 80));
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      int pxMouseX = DisplaySpace.mouseX(mouseX);
      int pxMouseY = DisplaySpace.mouseY(mouseY);
      DisplaySpace.push(graphics);
      this.selected = this.draggables.stream().filter(dmx -> dmx.module == this.editor.primary()).findFirst().orElse(null);
      if (this.dragging == null) {
         this.extractBackground(graphics, pxMouseX, pxMouseY, delta);
         if (this.gridEnabled) {
            this.renderGrid(graphics);
         }
      }

      if (this.dragging != null && this.showGuides) {
         this.renderAlignmentGuides(graphics);
      }

      for (HudEditorScreen.DraggableModule dm : this.draggables) {
         this.renderDraggableModule(graphics, dm, pxMouseX, pxMouseY);
      }

      for (HudEditorScreen.DraggableModule dm : this.draggables) {
         CubeOnUI.hudEditorLabel(
            graphics,
            this.font,
            dm.module.getDisplayName(),
            dm.label,
            dm.module.getHudBounds(),
            this.draggables.stream().filter(other -> other != dm).map(other -> other.module.getHudBounds()).toArray(int[][]::new)
         );
      }

      if (this.resizing != null) {
         this.renderPositionInfo(graphics, this.resizing);
      }

      if (this.dragging == null) {
         this.renderToolbar(graphics, pxMouseX, pxMouseY);
         if (this.configPanelOpen && this.configTarget != null) {
            this.renderConfigPanel(graphics, pxMouseX, pxMouseY);
         }
      }

      super.extractRenderState(graphics, mouseX, mouseY, delta);
      this.editor.render(graphics, pxMouseX, pxMouseY);
      DisplaySpace.pop(graphics);
   }

   private void renderGrid(GuiGraphicsExtractor graphics) {
      int lineColor = CubeOnUI.withAlpha(1154997472, 28);
      int x = 0;

      while (x <= this.screenWidth()) {
         graphics.fill(x, 0, x + 1, this.screenHeight(), lineColor);
         x += this.gridSize;
      }

      for (int y = 0; y <= this.screenHeight(); y += this.gridSize) {
         graphics.fill(0, y, this.screenWidth(), y + 1, lineColor);
      }
   }

   private void renderAlignmentGuides(GuiGraphicsExtractor graphics) {
      for (int x : this.activeGuidesX) {
         CubeOnUI.hudGuide(graphics, x, true, this.screenHeight());
      }

      for (int y : this.activeGuidesY) {
         CubeOnUI.hudGuide(graphics, y, false, this.screenWidth());
      }
   }

   private void renderDraggableModule(GuiGraphicsExtractor graphics, HudEditorScreen.DraggableModule dm, int mouseX, int mouseY) {
      dm.module.onRender(graphics, 0.0F);
      int[] bounds = this.getEditBounds(dm);
      CubeOnUI.hudSelection(graphics, bounds, this.editor.selected(dm.module), this.isHovered(dm, mouseX, mouseY));
   }

   private void renderToolbar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      float animVal = this.toolbarAnimation.getValue();
      int toolbarWidth = 320;
      int toolbarX = (this.screenWidth() - toolbarWidth) / 2;
      int toolbarY = 6;
      int currentHeight = (int)(28.0F + 38.0F * animVal);
      Fx.box(graphics, toolbarX, toolbarY, toolbarWidth, currentHeight, 8,
            CubeOnUI.withAlpha(Fx.CARD, 205), CubeOnUI.withAlpha(Fx.CARD_BORDER, 190));
      graphics.text(this.font, "HUD Editor", toolbarX + 8, toolbarY + 6, CubeOnUI.withAlpha(-1, 210), false);
      String gridInfo = this.gridSize + "px";
      graphics.text(this.font, gridInfo, toolbarX + toolbarWidth - this.font.width(gridInfo) - 30, toolbarY + 6, CubeOnUI.withAlpha(-6052957, 165), false);
      String collapseIcon = this.toolbarExpanded ? "▲" : "▼";
      graphics.text(this.font, collapseIcon, toolbarX + toolbarWidth - 16, toolbarY + 6, CubeOnUI.withAlpha(-6052957, 170), false);
      if (animVal > 0.5F) {
         int btnY = toolbarY + 22;
         int btnHeight = 18;
         int btnSpacing = 8;
         int btnX = toolbarX + 12;
         int gridStartX = btnX;
         String gridText = this.gridEnabled ? "⊞ Grid" : "⊟ Grid";
         int gridBtnWidth = this.font.width(gridText) + 12;
         CubeOnUI.button(graphics, btnX, btnY, gridBtnWidth, btnHeight, this.gridEnabled, false);
         graphics.text(this.font, gridText, btnX + 6, btnY + 5, this.gridEnabled ? -1 : -6052957, false);
         btnX += gridBtnWidth + btnSpacing;
         int snapStartX = btnX;
         String snapText = this.snapToGrid ? "◉ Snap" : "○ Snap";
         int snapBtnWidth = this.font.width(snapText) + 12;
         CubeOnUI.button(graphics, btnX, btnY, snapBtnWidth, btnHeight, this.snapToGrid, false);
         graphics.text(this.font, snapText, btnX + 6, btnY + 5, this.snapToGrid ? -1 : -6052957, false);
         btnX += snapBtnWidth + btnSpacing;
         int guidesStartX = btnX;
         String guidesText = this.showGuides ? "◈ Guides" : "◇ Guides";
         int guidesBtnWidth = this.font.width(guidesText) + 12;
         CubeOnUI.button(graphics, btnX, btnY, guidesBtnWidth, btnHeight, this.showGuides, false);
         graphics.text(this.font, guidesText, btnX + 6, btnY + 5, this.showGuides ? -1 : -6052957, false);
         int infoY = btnY + btnHeight + 4;
         int infoOn = CubeOnUI.withAlpha(-6052957, 150);
         int infoOff = CubeOnUI.withAlpha(-7697782, 90);
         graphics.text(this.font, "G · overlay", gridStartX + 2, infoY, this.gridEnabled ? infoOn : infoOff, false);
         graphics.text(this.font, "S · snap", snapStartX + 2, infoY, this.snapToGrid ? infoOn : infoOff, false);
         graphics.text(this.font, "A · align", guidesStartX + 2, infoY, this.showGuides ? infoOn : infoOff, false);
      }
   }

   private void renderConfigPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      float panelAnim = this.configPanelAnimation.getValue();
      if (!(panelAnim < 0.01F)) {
         int panelX = Math.min(this.configTarget.x + this.configTarget.width + 10, this.screenWidth() - 160 - 10);
         int panelY = Math.max(10, Math.min(this.configTarget.y, this.screenHeight() - 200));
         int panelHeight = 150;
         int currentWidth = (int)(160.0F * panelAnim);
         Fx.box(graphics, panelX, panelY, currentWidth, panelHeight, 8, Fx.CARD, Fx.CARD_BORDER);
         if (panelAnim > 0.5F) {
            Component title = CubeOnFonts.moduleName(this.configTarget.module.getDisplayName());
            graphics.text(this.font, title, panelX + 10, panelY + 10, -1, false);
            graphics.text(this.font, "Quick Actions", panelX + 10, panelY + 26, -7697782, false);
            int actionY = panelY + 45;
            graphics.text(this.font, CubeOnFonts.materialSymbolLabel("\uf053", "Reset Position"), panelX + 10, actionY, -6052957, false);
            actionY += 22;
            graphics.text(this.font, CubeOnFonts.materialSymbolLabel("\ue00f", "Center Horizontal"), panelX + 10, actionY, -6052957, false);
            actionY += 22;
            graphics.text(this.font, CubeOnFonts.materialSymbolLabel("\ue011", "Center Vertical"), panelX + 10, actionY, -6052957, false);
            actionY += 28;
            graphics.text(this.font, CubeOnFonts.materialSymbolLabel("\ue8b8", "Full Settings..."), panelX + 10, actionY, 0xFF46BA34, false);
         }
      }
   }

   private void renderPositionInfo(GuiGraphicsExtractor graphics, HudEditorScreen.DraggableModule dm) {
      String posText;
      if (this.resizing != null && dm == this.resizing) {
         posText = String.format("%d, %d  %.0f%%", dm.x, dm.y, dm.scale * 100.0F);
      } else {
         posText = String.format("%d, %d", dm.x, dm.y);
      }

      int posWidth = this.font.width(posText);
      int infoX = Math.max(4, (this.screenWidth() - posWidth) / 2);
      int infoY = this.screenHeight() - 34;
      CubeOnUI.squareRect(graphics, infoX - 5, infoY - 3, posWidth + 10, 14, 3, Fx.CHIP);
      graphics.text(this.font, posText, infoX, infoY, CubeOnUI.withAlpha(-6052957, 210), false);
   }

   private boolean isHovered(HudEditorScreen.DraggableModule dm, int mouseX, int mouseY) {
      return HudControls.contains(this.getEditBounds(dm), mouseX, mouseY);
   }

   private boolean isResizeHandleHovered(HudEditorScreen.DraggableModule dm, int mouseX, int mouseY) {
      return dm == this.selected && HudControls.cornerAt(this.getEditBounds(dm), mouseX, mouseY) >= 0;
   }

   private int[] getEditBounds(HudEditorScreen.DraggableModule dm) {
      dm.x = dm.module.getHudX();
      dm.y = dm.module.getHudY();
      dm.scale = dm.module.getHudScale();
      int[] bounds = dm.module.getHudBounds();
      dm.width = bounds[2];
      dm.height = bounds[3];
      return bounds;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      double mouseX = DisplaySpace.mouseX(event.x());
      double mouseY = DisplaySpace.mouseY(event.y());
      int button = event.button();
      this.editor.layout();
      if (this.editor.input.help.contains(mouseX, mouseY)) {
         return this.editor.input.click(mouseX, mouseY, HudEditorSupport.mouseButton(button));
      }

      if (this.configPanelOpen && this.configTarget != null && this.configPanelAnimation.getValue() > 0.5F) {
         int panelX = Math.min(this.configTarget.x + this.configTarget.width + 10, this.screenWidth() - 160 - 10);
         int panelY = Math.max(10, Math.min(this.configTarget.y, this.screenHeight() - 200));
         int panelHeight = 150;
         int currentWidth = (int)(160.0F * this.configPanelAnimation.getValue());
         if (mouseX >= panelX && mouseX <= panelX + currentWidth && mouseY >= panelY && mouseY <= panelY + panelHeight) {
            return this.handleConfigPanelClick((int)mouseX, (int)mouseY, panelX, panelY);
         }

         this.configPanelAnimation.animateTo(0.0F);
         this.configPanelOpen = false;
         return true;
      } else {
         if (this.editor.input.click(mouseX, mouseY, HudEditorSupport.mouseButton(button))) {
            return true;
         }

         if (button == 3) {
            for (HudEditorScreen.DraggableModule dm : this.draggables) {
               if (dm.module == this.editor.primary() && this.isHovered(dm, (int)mouseX, (int)mouseY)) {
                  this.configTarget = dm;
                  this.configPanelOpen = true;
                  this.configPanelAnimation.animateTo(1.0F);
                  return true;
               }
            }
         }

         if (button == 1) {
            if (this.configPanelOpen) {
               this.configPanelAnimation.animateTo(0.0F);
               this.configPanelOpen = false;
            }

            for (HudEditorScreen.DraggableModule dm : this.draggables) {
               if (this.isResizeHandleHovered(dm, (int)mouseX, (int)mouseY)) {
                  this.resizing = dm;
                  this.selected = dm;
                  this.resizeGesture = new HudResize(dm.module, HudControls.cornerAt(this.getEditBounds(dm), mouseX, mouseY), mouseX, mouseY);
                  return true;
               }
            }

            for (int i = this.draggables.size() - 1; i >= 0; i--) {
               HudEditorScreen.DraggableModule dm = this.draggables.get(i);
               if (dm.module == this.editor.primary() && this.isHovered(dm, (int)mouseX, (int)mouseY)) {
                  this.dragging = dm;
                  this.selected = dm;
                  this.dragOffsetX = (int)mouseX - dm.x;
                  this.dragOffsetY = (int)mouseY - dm.y;
                  return true;
               }
            }
         }

         if (this.toolbarExpanded && this.toolbarAnimation.getValue() > 0.5F) {
            int toolbarWidth = 360;
            int toolbarX = (this.screenWidth() - toolbarWidth) / 2;
            int toolbarY = 10;
            int currentHeight = (int)(66.0F * this.toolbarAnimation.getValue());
            if (mouseX >= toolbarX && mouseX <= toolbarX + toolbarWidth && mouseY >= toolbarY && mouseY <= toolbarY + currentHeight) {
               return this.handleToolbarClick((int)mouseX, (int)mouseY, toolbarX, toolbarY);
            }
         }

         if (button == 1) {
            this.selected = null;
         }

         return super.mouseClicked(event, bl);
      }
   }

   private boolean handleToolbarClick(int mouseX, int mouseY, int toolbarX, int toolbarY) {
      int btnY = toolbarY + 22;
      int btnHeight = 18;
      int btnSpacing = 8;
      int btnX = toolbarX + 12;
      String gridText = this.gridEnabled ? "⊞ Grid" : "⊟ Grid";
      int gridBtnWidth = this.font.width(gridText) + 12;
      if (mouseX >= btnX && mouseX <= btnX + gridBtnWidth && mouseY >= btnY && mouseY <= btnY + btnHeight) {
         this.gridEnabled = !this.gridEnabled;
         return true;
      } else {
         btnX += gridBtnWidth + btnSpacing;
         String snapText = this.snapToGrid ? "◉ Snap" : "○ Snap";
         int snapBtnWidth = this.font.width(snapText) + 12;
         if (mouseX >= btnX && mouseX <= btnX + snapBtnWidth && mouseY >= btnY && mouseY <= btnY + btnHeight) {
            this.snapToGrid = !this.snapToGrid;
            ClientPreferences.set("snapping", this.snapToGrid);
            ClientPreferences.save();
            return true;
         } else {
            btnX += snapBtnWidth + btnSpacing;
            String guidesText = this.showGuides ? "◈ Guides" : "◇ Guides";
            int guidesBtnWidth = this.font.width(guidesText) + 12;
            if (mouseX >= btnX && mouseX <= btnX + guidesBtnWidth && mouseY >= btnY && mouseY <= btnY + btnHeight) {
               this.showGuides = !this.showGuides;
               ClientPreferences.set("alignment_guides", this.showGuides);
               ClientPreferences.save();
               return true;
            } else {
               return true;
            }
         }
      }
   }

   private boolean handleConfigPanelClick(int mouseX, int mouseY, int panelX, int panelY) {
      if (this.configTarget == null) {
         return false;
      } else {
         int actionY = panelY + 45;
         int actionHeight = 16;
         if (mouseY >= actionY && mouseY <= actionY + actionHeight) {
            this.configTarget.module.resetHudPosition();
            this.configTarget.x = this.configTarget.module.getHudX();
            this.configTarget.y = this.configTarget.module.getHudY();
            this.configTarget.scale = this.configTarget.module.getHudScale();
            return true;
         } else {
            actionY += 22;
            if (mouseY >= actionY && mouseY <= actionY + actionHeight) {
               this.configTarget.x = (this.screenWidth() - this.configTarget.width) / 2;
               this.configTarget.module.setHudPosition(this.configTarget.x, this.configTarget.y);
               return true;
            } else {
               actionY += 22;
               if (mouseY >= actionY && mouseY <= actionY + actionHeight) {
                  this.configTarget.y = (this.screenHeight() - this.configTarget.height) / 2;
                  this.configTarget.module.setHudPosition(this.configTarget.x, this.configTarget.y);
                  return true;
               } else {
                  actionY += 28;
                  if (mouseY >= actionY && mouseY <= actionY + actionHeight) {
                     Minecraft.getInstance().gui.setScreen(new ModuleConfigScreen(this.configTarget.module, this));
                     return true;
                  } else {
                     return true;
                  }
               }
            }
         }
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      int button = event.button();
      if (this.editor.input.release(HudEditorSupport.mouseButton(button))) {
         HudPosition target = this.editor.input.takeContextTarget();
         if (target != null) {
            this.configTarget = this.draggables.stream().filter(dm -> dm.module == target).findFirst().orElse(null);
            this.configPanelOpen = this.configTarget != null;
            this.configPanelAnimation.animateTo(this.configPanelOpen ? 1.0F : 0.0F);
         }

         return true;
      } else {
         if (button == 1) {
            if (this.resizing != null) {
               this.resizing = null;
               this.resizeGesture = null;
               CubeOnClientMod.getInstance().getModuleManager().saveConfig();
               return true;
            }

            if (this.dragging != null) {
               this.dragging = null;
               CubeOnClientMod.getInstance().getModuleManager().saveConfig();
               this.activeGuidesX.clear();
               this.activeGuidesY.clear();
               return true;
            }
         }

         return super.mouseReleased(event);
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      double mouseX = DisplaySpace.mouseX(event.x());
      double mouseY = DisplaySpace.mouseY(event.y());
      if (this.editor.input.drag(mouseX, mouseY)) {
         return true;
      }

      if (this.resizing != null) {
         this.resizeGesture.drag(mouseX, mouseY, this.screenWidth(), this.screenHeight());
         this.getEditBounds(this.resizing);
         return true;
      }

      if (this.dragging == null) {
         return super.mouseDragged(event, deltaX, deltaY);
      }

      int newX = (int)mouseX - this.dragOffsetX;
      int newY = (int)mouseY - this.dragOffsetY;
      List<Module> targets = new ArrayList<>();

      for (HudEditorScreen.DraggableModule other : this.draggables) {
         targets.add(other.module);
      }

      HudAlignment.move(
         this.dragging.module,
         newX,
         newY,
         targets,
         this.screenWidth(),
         this.screenHeight(),
         DisplaySpace.pixelScale(),
         this.showGuides,
         this.activeGuidesX,
         this.activeGuidesY,
         this.snapToGrid ? this.gridSize : 0
      );
      this.getEditBounds(this.dragging);
      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizAmount, double vertAmount) {
      double pxMouseX = DisplaySpace.mouseX(mouseX);
      double pxMouseY = DisplaySpace.mouseY(mouseY);
      if (this.editor.input.scroll(pxMouseX, pxMouseY, vertAmount)) {
         return true;
      }

      if (this.toolbarExpanded && this.toolbarAnimation.getValue() > 0.5F) {
         int toolbarWidth = 360;
         int toolbarX = (this.screenWidth() - toolbarWidth) / 2;
         int toolbarY = 10;
         int currentHeight = (int)(66.0F * this.toolbarAnimation.getValue());
         if (pxMouseX >= toolbarX && pxMouseX <= toolbarX + toolbarWidth && pxMouseY >= toolbarY && pxMouseY <= toolbarY + currentHeight) {
            this.gridSize = vertAmount > 0.0 ? Math.min(50, this.gridSize + 5) : Math.max(5, this.gridSize - 5);
            ClientPreferences.set("snap_distance", this.gridSize);
            ClientPreferences.save();
            return true;
         }
      }

      if (this.isShiftKeyDown()) {
         this.gridSize = vertAmount > 0.0 ? Math.min(50, this.gridSize + 5) : Math.max(5, this.gridSize - 5);
         ClientPreferences.set("snap_distance", this.gridSize);
         ClientPreferences.save();
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizAmount, vertAmount);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      if (this.editor.key(keyCode, event.modifiers())) {
         return true;
      }

      if (keyCode == 23) {
         this.toolbarExpanded = !this.toolbarExpanded;
         this.toolbarAnimation.animateTo(this.toolbarExpanded ? 1.0F : 0.0F);
         return true;
      }

      if (keyCode == 10) {
         this.gridEnabled = !this.gridEnabled;
         return true;
      }

      if (keyCode == 22) {
         this.snapToGrid = !this.snapToGrid;
         ClientPreferences.set("snapping", this.snapToGrid);
         ClientPreferences.save();
         return true;
      }

      if (keyCode == 4) {
         this.showGuides = !this.showGuides;
         ClientPreferences.set("alignment_guides", this.showGuides);
         ClientPreferences.save();
         return true;
      }

      if ((keyCode == 46 || keyCode == 87) && this.selected != null) {
         float step = this.isShiftKeyDown() ? 0.5F : 0.1F;
         this.selected.setScale(this.selected.scale + step);
         this.selected.module.resizeHud(this.selected.scale, this.screenWidth(), this.screenHeight());
         return true;
      }

      if ((keyCode == 45 || keyCode == InputConstants.getKey("key.keyboard.keypad.subtract").getValue()) && this.selected != null) {
         float step = this.isShiftKeyDown() ? 0.5F : 0.1F;
         this.selected.setScale(this.selected.scale - step);
         this.selected.module.resizeHud(this.selected.scale, this.screenWidth(), this.screenHeight());
         return true;
      }

      if ((keyCode == 39 || keyCode == 98) && this.selected != null) {
         this.selected.module.resetHudScale();
         this.getEditBounds(this.selected);
         CubeOnClientMod.getInstance().getModuleManager().saveConfig();
         return true;
      }

      if (this.selected != null) {
         int nudge = this.isShiftKeyDown() ? 10 : 1;
         boolean moved = false;
         switch (keyCode) {
            case 79:
               this.selected.x = Math.min(this.screenWidth() - this.selected.width, this.selected.x + nudge);
               moved = true;
               break;
            case 80:
               this.selected.x = Math.max(0, this.selected.x - nudge);
               moved = true;
               break;
            case 81:
               this.selected.y = Math.min(this.screenHeight() - this.selected.height, this.selected.y + nudge);
               moved = true;
               break;
            case 82:
               this.selected.y = Math.max(0, this.selected.y - nudge);
               moved = true;
         }

         if (moved) {
            if (this.snapToGrid) {
               this.selected.x = Math.round((float)this.selected.x / this.gridSize) * this.gridSize;
               this.selected.y = Math.round((float)this.selected.y / this.gridSize) * this.gridSize;
            }

            this.selected.module.setHudPosition(this.selected.x, this.selected.y);
            return true;
         }
      }

      return super.keyPressed(event);
   }

   public void onClose() {
      CubeOnClientMod.getInstance().getModuleManager().saveConfig();
      super.onClose();
   }

   public void removed() {
      CubeOnClientMod.getInstance().getModuleManager().saveConfig();
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static class DraggableModule {
      final HudEditorLabel label = new HudEditorLabel();
      Module module;
      int x;
      int y;
      int width;
      int height;
      float scale;

      DraggableModule(Module module, int x, int y) {
         this.module = module;
         this.x = x;
         this.y = y;
         this.scale = module.getHudScale();
         this.updateDimensions();
      }

      void updateDimensions() {
         this.width = (int)(this.module.getHudWidth() * this.scale);
         this.height = (int)(this.module.getHudHeight() * this.scale);
      }

      void setScale(float newScale) {
         this.scale = Math.max(0.5F, Math.min(10.0F, newScale));
         this.updateDimensions();
      }
   }
}
