package net.cubeonclient.hud.gui.screens;

import com.cubeon.client.ui.MenuLayout;
import com.cubeon.client.hud.CubeonHud;
import com.cubeon.client.hud.CubeonHudConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.ClientSettings;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.FxDialog;
import net.cubeonclient.hud.gui.FxPrefs;
import net.cubeonclient.hud.gui.FxRows;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.Motion;
import net.cubeonclient.hud.layout.SettingSection;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.cubeonclient.hud.modules.settings.TextSetting;
import net.cubeonclient.hud.render.LiveView;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ModuleConfigScreen extends Screen implements MenuShell.MenuPage {
   private static final int LEFT_W = MenuLayout.SETTINGS_LEFT_W;
   private static final int COLUMN_GAP = MenuLayout.SETTINGS_GAP;
   private static final int SECTION_GAP = 12;
   private static final int PREVIEW_H = MenuLayout.SETTINGS_PREVIEW_H;
   private static final String KEY_HINT = "Click a key to change it. Right-click or the × clears it.";
   private static final Map<String, Float> DEFAULT_SIZES = new HashMap<>();
   private final Module module;
   private final Screen parent;
   private final Screen openedOver;
   private final boolean previewSupported;
   private final WorldPreview world;
   private final CubeonHud.Overlay classicHud;
   private final List<BooleanSetting> classicOptions;
   private int boxX;
   private int boxY;
   private int boxW;
   private int boxH;
   private boolean holding;
   private final List<FxRows.Section> sections = new ArrayList<>();
   private final List<FxRows.Section> rightSections = new ArrayList<>();
   private FxRows.Section sizeSection;
   private int sizeIndex = -1;
   private final Motion.Scroll scroll = new Motion.Scroll();
   private FxDialog dialog;
   private boolean saveOnRelease;
   private boolean editorKeyArmed;

   public ModuleConfigScreen(Module module, Screen parent) {
      super(Component.literal(module.getDisplayName() + " Settings"));
      this.module = module;
      this.parent = parent;
      this.classicHud = CubeonHud.overlayOf(module);
      this.classicOptions = this.classicOptions();
      this.world = module instanceof WorldPreview preview ? preview : null;
      this.previewSupported = this.world != null
         || module.isHudVisible()
         || module.getName().equals("Block Overlay");
      Screen from = MenuShell.isMenu(parent) ? Minecraft.getInstance().gui.screen() : parent;
      this.openedOver = MenuShell.isMenu(from) ? MenuShell.origin() : from;
   }

   public static boolean previewing(Module module) {
      Minecraft mc = Minecraft.getInstance();
      return mc.gui.screen() instanceof ModuleConfigScreen page
         && page.module == module
         && page.world != null
         && mc.player != null
         && mc.level != null
         && FxPrefs.showPreview();
   }

   private boolean clientSettings() {
      return this.module instanceof ClientSettings;
   }

   private boolean twoColumns() {
      return this.clientSettings();
   }

   private void save() {
      this.saveOnRelease = false;
      if (this.clientSettings()) {
         ((ClientSettings)this.module).savePreferences();
      } else {
         CubeOnClientMod.getInstance().getModuleManager().requestSave();
      }
   }

   private void changed() {
      if (this.clientSettings()) {
         if (Motion.down()) {
            this.saveOnRelease = true;
         } else {
            this.save();
         }
      } else {
         CubeOnClientMod.getInstance().getModuleManager().requestSave();
      }
   }

   public void added() {
      super.added();
      MenuShell.added(this.openedOver);
      if (this.world != null) {
         this.world.previewOpened();
      }
   }

   private static String sectionTitle(SettingSection section) {
      return switch (section) {
         case OWN_NAMETAG -> "Own nametag";
         case VISIBILITY -> "HUD visibility";
         case EDITOR -> "HUD editor";
         case KEYBINDS -> "Keys";
         case PERFORMANCE -> "When tabbed out";
         default -> section.title;
      };
   }

   private SettingSection sectionOf(Setting<?> setting) {
      return this.clientSettings() && setting.getName().startsWith("menu_") ? SettingSection.INTERFACE : SettingSection.of(setting);
   }

   private FxRows.Row sizeRow() {
      float normal = this.normalSize();
      return new FxRows.SliderRow("Size", normal * 0.5, normal * 3.0, normal * 0.05, this.module::getHudScale, v -> {
         this.module.resizeHud((float)v, DisplaySpace.width(), DisplaySpace.height());
         this.changed();
      }).percent(normal, 5.0, false).keyed(this.module.getName() + "#size").describe("How big this HUD item is.");
   }

   protected void repositionElements() {
      if (this.sizeSection != null && this.sizeIndex >= 0 && this.sizeIndex < this.sizeSection.rows.size()) {
         this.sizeSection.rows.set(this.sizeIndex, this.sizeRow());
      }
   }

   protected void init() {
      this.blurRows();
      this.sections.clear();
      this.rightSections.clear();
      this.sizeSection = null;
      this.sizeIndex = -1;
      Map<SettingSection, FxRows.Section> bySection = new LinkedHashMap<>();

      for (SettingSection section : SettingSection.values()) {
         String title = this.clientSettings() && section == SettingSection.CONTENT ? "Title screen" : sectionTitle(section);
         bySection.put(section, new FxRows.Section(title));
      }

      if (!this.clientSettings()) {
         FxRows.Section general = bySection.get(SettingSection.GENERAL);
         general.add(
            new FxRows.KeyRow("Key", () -> KeybindManager.keyOf(this.module), () -> KeybindManager.modifiersOf(this.module), (code, mods) -> {
                  KeybindManager.setKey(this.module, code, mods);
                  this.changed();
               })
               .allowMouse()
               .note(() -> KeybindManager.sharedNote(KeybindManager.keyOf(this.module), KeybindManager.modifiersOf(this.module), this.module))
               .keyed(this.module.getName() + "#key")
               .describe(
                  this.module.getName().equals("Waypoints")
                     ? "Key that opens your waypoint list while this mod is on."
                     : (this.module.isHotkeyOnly() ? "Key that uses this mod." : "Key that turns this mod on or off.")
               )
         );
         if (this.previewSupported && this.world == null) {
            this.sizeSection = general;
            this.sizeIndex = general.rows.size();
            general.add(this.sizeRow());
         }
      }

      for (Setting<?> setting : this.editableSettings()) {
         FxRows.Row row = this.rowFor(setting);
         if (row != null) {
            row.visibleWhen(setting::isVisible);
            row.keyed(setting);
            row.describe(setting.getDescription());
            bySection.get(this.sectionOf(setting)).add(row);
         }
      }

      for (Entry<SettingSection, FxRows.Section> entry : bySection.entrySet()) {
         if (!entry.getValue().rows.isEmpty()) {
            boolean right = this.clientSettings() && (entry.getKey() == SettingSection.KEYBINDS || entry.getKey() == SettingSection.PERFORMANCE);
            (right ? this.rightSections : this.sections).add(entry.getValue());
         }
      }
   }

   private List<Setting<?>> editableSettings() {
      List<Setting<?>> settings = this.module.getSettings();
      if (this.classicHud == null) return settings;
      List<Setting<?>> supported = new ArrayList<>();
      for (Setting<?> setting : settings) {
         if (CubeonHud.supportsSetting(this.classicHud, this.module.getHudAppearance(), setting)) {
            supported.add(setting);
         }
      }
      supported.addAll(this.classicOptions);
      return supported;
   }

   private List<BooleanSetting> classicOptions() {
      CubeonHudConfig config = CubeonHudConfig.get();
      if (this.classicHud == CubeonHud.Overlay.ARMOR) {
         return List.of(
            classicToggle("show_helmet", "Show the helmet", true, () -> config.showArmorHelmet, value -> config.showArmorHelmet = value),
            classicToggle("show_chestplate", "Show the chestplate", true, () -> config.showArmorChest, value -> config.showArmorChest = value),
            classicToggle("show_leggings", "Show the leggings", true, () -> config.showArmorLegs, value -> config.showArmorLegs = value),
            classicToggle("show_boots", "Show the boots", true, () -> config.showArmorFeet, value -> config.showArmorFeet = value)
         );
      }
      if (this.classicHud == CubeonHud.Overlay.CLOCK) {
         return List.of(classicToggle("world_clock", "Show Minecraft world time", false,
            () -> config.worldClock, value -> config.worldClock = value));
      }
      return List.of();
   }

   private static BooleanSetting classicToggle(String key, String description, boolean defaultValue,
                                               BooleanSupplier read, Consumer<Boolean> write) {
      return new BooleanSetting(key, description, defaultValue) {
         @Override
         public Boolean getValue() {
            return read.getAsBoolean();
         }

         @Override
         public void setValue(Boolean value) {
            if (value != read.getAsBoolean()) {
               write.accept(value);
               CubeonHudConfig.save();
            }
         }
      };
   }

   private float normalSize() {
      float normal = this.module.getNormalHudScale();
      if (normal > 0.0F) {
         return normal;
      }

      if (this.module.usesDefaultHudScale()) {
         float size = this.module.getHudScale();
         if (size > 0.0F) {
            DEFAULT_SIZES.put(this.module.getName(), size);
         }
      }

      Float known = DEFAULT_SIZES.get(this.module.getName());
      return known != null && known > 0.0F ? known : 2.0F;
   }

   private FxRows.Row rowFor(Setting<?> setting) {
      String label = FxRows.label(setting.getName(), setting.getDisplayName());
      if (setting instanceof BooleanSetting bs) {
         return new FxRows.ToggleRow(label, bs::getValue, v -> {
            bs.setValue(v);
            this.changed();
         });
      } else if (!(setting instanceof NumberSetting ns)) {
         if (setting instanceof ModeSetting ms) {
            return new FxRows.ModeRow(label, ms.getModes(), ms::getValue, v -> {
               ms.setValue(v);
               this.changed();
            });
         } else if (setting instanceof ColorSetting cs) {
            return new FxRows.ColorRow(label, cs::getValue, v -> {
               cs.setValue(v);
               this.changed();
            });
         } else if (setting instanceof TextSetting ts) {
            return new FxRows.TextRow(label, ts::getValue, v -> {
               ts.setValue(v);
               this.changed();
            });
         } else if (setting instanceof KeybindSetting ks) {
            if (this.module instanceof ZoomModule zoom && ks.getName().equals("activation_key")) {
               return new FxRows.KeyRow(label, ks::getKey, zoom::getActivationModifiers, (code, mods) -> {
                  zoom.setActivationKey(code, mods);
                  this.changed();
               }).allowMouse().note(() -> KeybindManager.sharedNote(ks.getKey(), zoom.getActivationModifiers(), ks));
            } else {
               Object owner = ks;
               if (this.clientSettings() && ks.getName().startsWith("client_shortcut_")) {
                  try {
                     owner = KeybindManager.getInstance().clientShortcuts()[Integer.parseInt(ks.getName().substring("client_shortcut_".length()))];
                  } catch (RuntimeException e) {
                     owner = ks;
                  }
               }

               Object self = owner;
               return new FxRows.KeyRow(label, ks::getKey, () -> 0, (code, mods) -> {
                  ks.setKey(code);
                  this.changed();
               }).note(() -> KeybindManager.sharedNote(ks.getKey(), 0, self));
            }
         } else {
            return null;
         }
      } else {
         FxRows.SliderRow row = new FxRows.SliderRow(label, ns.getMin(), ns.getMax(), ns.getStep(), ns::getValue, v -> {
            ns.setValue(v);
            this.changed();
         });
         String name = ns.getName().toLowerCase(Locale.ROOT);
         if ((name.contains("opacity") || name.contains("alpha")) && ns.getMin() == 0.0 && ns.getMax() == 255.0) {
            row.percent(255.0, 1.0, true);
         } else if (name.equals("menu_scale")) {
            row.percent(1.0, 5.0, false);
         } else if (name.equals("menu_dim")) {
            row.percent(100.0, 5.0, true);
         } else if (name.equals("background_corners")) {
            row.percent(100.0, 5.0, true);
         } else if (name.equals("label_size")) {
            row.percent(100.0, 5.0, true);
         }

         return row;
      }
   }

   private void resetAll() {
      this.editableSettings().forEach(Setting::reset);
      if (this.previewSupported && this.world == null && !this.clientSettings()) {
         this.module.resetHudScale();
      }

      this.save();
      this.init();
   }

   private void blurRows() {
      for (FxRows.Section section : this.sections) {
         section.blur();
      }

      for (FxRows.Section section : this.rightSections) {
         section.blur();
      }
   }

   private int leftW() {
      return this.twoColumns() ? (MenuShell.contentW() - COLUMN_GAP) / 2 : LEFT_W;
   }

   private static int height(List<FxRows.Section> list, int gap) {
      int total = 0;

      for (FxRows.Section section : list) {
         total += section.height() + gap;
      }

      return Math.max(0, total - gap);
   }

   private int sectionGap() {
      return this.twoColumns() ? 18 : 12;
   }

   private int rightExtra() {
      return this.clientSettings() ? 30 : 0;
   }

   private float maxScroll() {
      int left = height(this.sections, this.sectionGap()) + (this.clientSettings() ? 0 : 30);
      int right = this.twoColumns() ? height(this.rightSections, this.sectionGap()) + this.rightExtra() : 0;
      return Math.max(0, Math.max(left, right) - MenuShell.bodyH());
   }

   private int closeX(Fx.Canvas c) {
      return MenuShell.contentX(c) + MenuShell.contentW() - 56;
   }

   private String resetLabel() {
      return this.clientSettings() ? "Reset Settings" : "Reset";
   }

   private int resetX(Fx.Canvas c) {
      return this.closeX(c) - 12 - MenuShell.labelButtonW(this.resetLabel());
   }

   private String stateLabel() {
      if (this.module.isHotkeyOnly()) {
         return this.module.getKeyBinding() == 0 ? "Set a key" : "Key set";
      } else {
         return this.module.isEnabled() ? "Enabled" : "Disabled";
      }
   }

   private boolean stateOn() {
      return this.module.isHotkeyOnly() ? this.module.getKeyBinding() != 0 : this.module.isEnabled();
   }

   private int stateW() {
      return Math.max(MenuShell.labelButtonW("Disabled"), MenuShell.labelButtonW(this.stateLabel()));
   }

   private int stateX(Fx.Canvas c) {
      return this.resetX(c) - 12 - this.stateW();
   }

   private int rightX(Fx.Canvas c) {
      return MenuShell.contentX(c) + this.leftW() + COLUMN_GAP;
   }

   private int rightW() {
      return MenuShell.contentW() - this.leftW() - COLUMN_GAP;
   }

   private boolean modal() {
      return this.dialog != null || MenuShell.closing();
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      MenuShell.backdrop(graphics);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Fx.Canvas c = Fx.begin(g, mouseX, mouseY);
      MenuShell.dialogOpen(this.dialog != null);
      MenuShell.drawFrame(g, c, this.clientSettings() ? MenuShell.Page.SETTINGS : MenuShell.Page.MODS);
      MenuShell.beginPage(g, c);
      int x = MenuShell.contentX(c);
      int barY = MenuShell.barY(c);
      MenuShell.beginRow(g, -1);
      if (this.clientSettings()) {
         MenuShell.drawTitle(g, x, barY, this.resetX(c) - 12 - x, null, "Settings", "Configure your CubeOnClient preferences.");
      } else {
         MenuShell.drawIconButton(g, c, x, barY, "\ue5c4");
         int titleX = x + 56 + 12;
         MenuShell.drawTitle(g, titleX, barY, this.stateX(c) - 12 - titleX, CubeOnUI.icon(this.module), this.module.getDisplayName(), "Mod settings");
         boolean stateHover = !this.modal() && Fx.in(c.mx, c.my, this.stateX(c), barY, this.stateW(), 56);
         MenuShell.drawBarStateButton(g, this.stateX(c), barY, this.stateW(), this.stateOn(), stateHover, this.stateLabel(), this.module);
      }

      MenuShell.drawLabelButton(g, c, this.resetX(c), barY, this.resetLabel());
      MenuShell.drawIconButton(g, c, this.closeX(c), barY, "\ue5cd");
      MenuShell.endRow(g);
      int bodyY = MenuShell.bodyY(c);
      int bodyH = MenuShell.bodyH();
      float max = this.maxScroll();
      float scrolled = this.scroll.update(max);
      boolean inBody = !this.modal() && !this.scroll.dragging() && Fx.in(c.mx, c.my, x, bodyY, MenuShell.contentW(), bodyH);
      int mx = inBody ? c.mx : -1000;
      int my = c.my + Math.round(scrolled);
      MenuShell.beginRow(g, 0);
      Fx.clip(g, x, bodyY, this.leftW(), bodyH);
      Fx.scrollBegin(g, scrolled);
      int y = bodyY;

      for (FxRows.Section section : this.sections) {
         section.draw(g, x, y, this.leftW(), mx, my);
         y += section.height() + this.sectionGap();
      }

      if (!this.clientSettings()) {
         Fx.text(g, Fx.fit("Click a key to change it. Right-click or the × clears it.", this.leftW() - 8, 13.0F, false), x + 4, y + 2, 13.0F, false, -6643544);
      }

      Fx.scrollEnd(g);
      Fx.unclip(g);
      MenuShell.endRow(g);
      MenuShell.beginRow(g, 1);
      if (this.twoColumns()) {
         Fx.clip(g, this.rightX(c), bodyY, this.rightW(), bodyH);
         Fx.scrollBegin(g, scrolled);
         y = bodyY;

         for (FxRows.Section section : this.rightSections) {
            section.draw(g, this.rightX(c), y, this.rightW(), mx, my);
            y += section.height() + this.sectionGap();
         }

         String conflicts = ((ClientSettings)this.module).conflicts();
         boolean clash = !conflicts.startsWith("No ");
         Fx.text(
            g,
            Fx.fit(clash ? conflicts : "Click a key to change it. Right-click or the × clears it.", this.rightW() - 8, 13.0F, false),
            this.rightX(c) + 4,
            y + 2,
            13.0F,
            false,
            clash ? 0xFF46BA34 : -6643544
         );
         Fx.scrollEnd(g);
         Fx.unclip(g);
      } else {
         this.drawPreview(g, c, delta);
      }

      MenuShell.endRow(g);
      this.scroll.drawBar(g, MenuShell.scrollbarX(c), bodyY, bodyH, max, c.mx, c.my);
      MenuShell.endPage(g);
      FxRows.Row hovered = null;
      if (inBody) {
         for (FxRows.Section section : this.sections) {
            if (hovered == null) {
               hovered = section.hovered(c.mx, my);
            }
         }

         for (FxRows.Section section : this.rightSections) {
            if (hovered == null) {
               hovered = section.hovered(c.mx, my);
            }
         }
      }

      MenuShell.tooltip(g, c, hovered, hovered == null ? null : hovered.description());
      if (this.dialog != null) {
         this.dialog.draw(g, c, MenuShell.panelX(c), MenuShell.panelY(c), MenuShell.PANEL_W, MenuShell.PANEL_H, 10);
         if (this.dialog.done()) {
            this.dialog = null;
         }
      }

      MenuShell.endFrame(g);
      Fx.end(g);
   }

   private int previewCardH() {
      if (!this.previewSupported) {
         return 178;
      }

      int target = FxPrefs.showPreview() ? 378 : 54;
      return Math.round(Motion.glide("fx-preview-height", target, 160));
   }

   private void drawPreview(GuiGraphicsExtractor g, Fx.Canvas c, float delta) {
      int x = this.rightX(c);
      int y = MenuShell.bodyY(c);
      int w = this.rightW();
      boolean show = this.previewSupported && FxPrefs.showPreview();
      Fx.text(g, this.previewSupported ? "Mod Preview" : "About", x + 4, y + 8, 16.0F, true, -1);
      int cardY = y + 26;
      int cardH = this.previewCardH();
      Fx.box(g, x, cardY, w, cardH, 14, Fx.CARD, Fx.CARD_BORDER);
      if (!this.previewSupported) {
         Fx.round(g, x + 14, cardY + 14, 72, 72, 16, Fx.CHIP);
         Fx.image(g, CubeOnUI.icon(this.module), x + 14 + 12, cardY + 14 + 12, 48, 48, -1);
         Fx.text(g, Fx.fit(this.module.getDisplayName(), w - 114, 17.0F, true), x + 100, cardY + 38, 17.0F, true, -1);
         Fx.text(g, this.module.getCategory().getDisplayName(), x + 100, cardY + 62, 14.0F, false, -6052957);
         int ly = cardY + 110;

         for (String line : Fx.wrap(this.module.getDescription() == null ? "" : this.module.getDescription(), w - 28, 14.0F, false, 3)) {
            Fx.text(g, line, x + 14, ly, 14.0F, false, -6052957);
            ly += 20;
         }
      } else {
         int rowY = cardY + cardH - 14 - 26;
         boolean rowHover = !this.modal() && Fx.in(c.mx, c.my, x, rowY - 6, w, 38);
         float tint = Fx.anim("fx-preview-row", rowHover, 120);
         if (tint > 0.01F) {
            Fx.round(g, x + 3, rowY - 5, w - 6, 36, 9, Fx.alpha(-1, Math.round(9.0F * tint)));
         }

         Fx.text(g, "Show preview", x + 14, rowY + 13, 15.0F, false, -1);
         Fx.toggle(g, x + w - 14 - 46, rowY, show, rowHover, "fx-preview");
         int room = rowY - 14 - (cardY + 14);
         if (room >= 40) {
            int bx = x + 14;
            int by = cardY + 14;
            int bw = w - 28;
            int bh = Math.min(PREVIEW_H, room);
            Fx.round(g, bx, by, bw, bh, 10, Fx.PANEL);
            Fx.clip(g, bx + 2, by + 2, bw - 4, bh - 4);
            this.boxX = bx;
            this.boxY = by;
            this.boxW = bw;
            this.boxH = bh;
            if (this.world == null || (this.minecraft.player == null || this.minecraft.level == null) && !this.world.previewsRealSize()) {
               int imgW = Math.round(566.8571F);
               Fx.image(g, Fx.VERSION_ART, bx + (bw - imgW) / 2, by, imgW, PREVIEW_H, -5197648);
               if ((this.minecraft.player != null || this.classicHud != null) && bh >= PREVIEW_H) {
                  float s = c.scale;
                  g.pose().pushMatrix();
                  g.pose().scale(1.0F / s, 1.0F / s);

                  try {
                     this.module
                        .withHudPreview(
                           Math.round(bx * s), Math.round(by * s), Math.round(bw * s), Math.round(PREVIEW_H * s), () -> {
                              if (!CubeonHud.drawEditorPreview(g, this.module)) this.module.onRender(g, delta);
                           }
                        );
                  } catch (RuntimeException e) {
                     CubeOnClientMod.LOGGER.debug("Preview failed for {}", this.module.getName(), e);
                  }

                  g.pose().popMatrix();
               } else if (this.minecraft.player == null) {
                  String hint = "Join a world to see it live";
                  int tw = Fx.textW(hint, 14.0F, false);
                  Fx.round(g, bx + bw / 2 - tw / 2 - 12, by + bh / 2 - 15, tw + 24, 30, 9, Fx.alpha(Fx.CARD, 208));
                  Fx.textCentered(g, hint, bx + bw / 2.0F, by + bh / 2.0F, 14.0F, false, -2236963);
               }

               Fx.unclip(g);
            } else {
               try {
                  this.drawWorldPreview(g, bx, by, bw, bh);
               } catch (RuntimeException e) {
                  CubeOnClientMod.LOGGER.debug("Preview failed for {}", this.module.getName(), e);
               }

               Fx.unclip(g);
            }
         }
      }
   }

   private void drawWorldPreview(GuiGraphicsExtractor g, int bx, int by, int bw, int bh) {
      if (this.holding && (!previewing(this.module) || !this.world.previewHolds())) {
         this.hold(false);
      }

      if (bh >= 80) {
         if (this.world.previewsRealSize()) {
            this.drawRealSizePreview(g, bx, by, bw, bh);
         } else if (!LiveView.request()) {
            if (LiveView.unavailable()) {
               String sorry = "The live preview isn't available here.";
               int sw = Fx.textW(sorry, 14.0F, false);
               Fx.round(g, bx + bw / 2 - sw / 2 - 12, by + bh / 2 - 15, sw + 24, 30, 9, Fx.alpha(Fx.CARD, 208));
               Fx.textCentered(g, sorry, bx + bw / 2.0F, by + bh / 2.0F, 14.0F, false, -2236963);
            }
         } else {
            float[] focus = this.world.previewFocus();
            RenderTarget screen = this.minecraft.gameRenderer.mainRenderTarget();
            float across = (focus[2] - focus[0]) * Math.max(1, screen.width);
            float down = (focus[3] - focus[1]) * Math.max(1, screen.height);
            if (!(across <= 0.0F) && !(down <= 0.0F)) {
               int pw = bw - 4;
               int ph = Math.round(pw * down / across);
               if (ph > bh - 4) {
                  ph = bh - 4;
                  pw = Math.round(ph * across / down);
               }

               if (pw >= 1 && ph >= 1) {
                  Fx.view(g, LiveView.PICTURE, bx + (bw - pw) / 2, by + (bh - ph) / 2, pw, ph, focus[0], focus[1], focus[2], focus[3]);
                  String note = this.world.previewNeedsFirstPerson() && !this.minecraft.options.getCameraType().isFirstPerson()
                     ? this.firstPersonNote()
                     : this.world.previewNote();
                  if (note != null && !note.isEmpty()) {
                     String line = Fx.fit(note, bw - 36, 13.0F, false);
                     int tw = Fx.textW(line, 13.0F, false);
                     Fx.round(g, bx + bw / 2 - tw / 2 - 10, by + 8, tw + 20, 26, 8, Fx.alpha(Fx.CARD, 208));
                     Fx.textCentered(g, line, bx + bw / 2.0F, by + 8 + 13, 13.0F, false, -2236963);
                  }
               }
            }
         }
      }
   }

   private void drawRealSizePreview(GuiGraphicsExtractor g, int bx, int by, int bw, int bh) {
      RenderTarget screen = this.minecraft.gameRenderer.mainRenderTarget();
      int screenW = screen == null ? this.minecraft.getWindow().getWidth() : screen.width;
      int screenH = screen == null ? this.minecraft.getWindow().getHeight() : screen.height;
      boolean inWorld = this.minecraft.player != null && this.minecraft.level != null;
      if (inWorld && LiveView.request()) {
         Fx.viewMiddle(g, LiveView.PICTURE, bx + 2, by + 2, bw - 4, bh - 4, screenW, screenH);
      } else {
         if (inWorld && !LiveView.unavailable()) {
            return;
         }

         int imgW = Math.round(566.8571F);
         Fx.image(g, Fx.VERSION_ART, bx + (bw - imgW) / 2, by, imgW, PREVIEW_H, -5197648);
      }

      Fx.overMiddle(g, bx + 2, by + 2, bw - 4, bh - 4, screenW, screenH, () -> this.world.previewOverlay(g));
   }

   private String firstPersonNote() {
      try {
         KeyMapping key = this.minecraft.options.keyTogglePerspective;
         if (!key.isUnbound()) {
            return "Switch to first person (" + key.getTranslatedKeyMessage().getString() + ") to see it.";
         }
      } catch (RuntimeException var2) {
      }

      return "Switch to first person to see it.";
   }

   private void hold(boolean down) {
      if (this.holding != down) {
         this.holding = down;
         if (this.world != null) {
            this.world.previewHeld(down);
         }
      }
   }

   private void askReset() {
      if (this.clientSettings()) {
         this.dialog = new FxDialog("Reset settings?", "The options on this page go back to how they came. Your mods and their settings are not touched.")
            .button("Cancel", 0, null)
            .button("Reset settings", 3, this::resetAll);
      } else {
         this.dialog = new FxDialog(
               "Reset " + this.module.getDisplayName() + "?",
               "Its settings" + (this.previewSupported && this.world == null ? " and size" : "") + " go back to how they came. This cannot be undone."
            )
            .button("Cancel", 0, null)
            .button("Reset", 3, this::resetAll);
      }
   }

   private void goUp() {
      if (!this.clientSettings() && MenuShell.isMenu(this.parent)) {
         MenuShell.go(this.parent);
      } else if (!this.clientSettings() && this.parent != null) {
         MenuShell.closeTo(this.parent);
      } else {
         MenuShell.closeToOrigin();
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
      int barY = MenuShell.barY(c);
      int x = MenuShell.contentX(c);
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
         int bodyY = MenuShell.bodyY(c);
         int bodyH = MenuShell.bodyH();
         boolean inBody = Fx.in(mx, my, x, bodyY, MenuShell.contentW(), bodyH);
         if (!inBody) {
            this.blurRows();
         }

         if (button == 3
            && this.world != null
            && previewing(this.module)
            && this.world.previewHolds()
            && Fx.in(mx, my, this.boxX, this.boxY, this.boxW, this.boxH)) {
            this.hold(true);
            return true;
         }

         if (button == 1) {
            if (MenuShell.navigationClick(c, mx, my, this.clientSettings() ? MenuShell.Page.SETTINGS : null, this)) {
               return true;
            }

            if (!this.clientSettings() && Fx.in(mx, my, x, barY, 56, 56)) {
               MenuShell.click();
               this.goUp();
               return true;
            }

            if (Fx.in(mx, my, this.closeX(c), barY, 56, 56)) {
               MenuShell.click();
               MenuShell.closeToOrigin();
               return true;
            }

            if (Fx.in(mx, my, this.resetX(c), barY, MenuShell.labelButtonW(this.resetLabel()), 56)) {
               MenuShell.click();
               this.askReset();
               return true;
            }

            if (!this.clientSettings() && Fx.in(mx, my, this.stateX(c), barY, this.stateW(), 56)) {
               if (!this.module.isHotkeyOnly()) {
                  MenuShell.click();
                  CubeOnClientMod.getInstance().getModuleManager().toggleModule(this.module);
               }

               return true;
            }

            if (this.scroll.pressBar(mx, my, MenuShell.scrollbarX(c), bodyY, bodyH, this.maxScroll())) {
               return true;
            }

            if (!this.clientSettings() && this.previewSupported) {
               int cardY = bodyY + 26;
               if (Fx.in(mx, my, this.rightX(c), cardY + this.previewCardH() - 14 - 26 - 6, this.rightW(), 38)) {
                  MenuShell.click();
                  FxPrefs.setShowPreview(!FxPrefs.showPreview());
                  return true;
               }
            }
         }

         if (inBody) {
            int lmy = my + Math.round(this.scroll.value());
            boolean used = false;

            for (FxRows.Section section : this.sections) {
               used |= section.click(mx, lmy, button);
            }

            for (FxRows.Section section : this.rightSections) {
               used |= section.click(mx, lmy, button);
            }

            if (used) {
               return true;
            }
         }

         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.dialog == null && !MenuShell.closing()) {
         Fx.Canvas c = Fx.canvas(event.x(), event.y());
         if (this.scroll.dragging()) {
            this.scroll.dragBar(c.my, MenuShell.bodyY(c), MenuShell.bodyH(), this.maxScroll());
            return true;
         }

         int lmy = c.my + Math.round(this.scroll.value());

         for (FxRows.Section section : this.sections) {
            section.drag(c.mx, lmy);
         }

         for (FxRows.Section section : this.rightSections) {
            section.drag(c.mx, lmy);
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (event.button() == 3) {
         this.hold(false);
      }

      Motion.down(false);
      this.scroll.release();

      for (FxRows.Section section : this.sections) {
         section.release();
      }

      for (FxRows.Section section : this.rightSections) {
         section.release();
      }

      if (this.saveOnRelease) {
         this.save();
      }

      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (!this.modal()) {
         this.scroll.wheel(vertical, this.maxScroll());
      }

      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      if (MenuShell.closing()) {
         return true;
      }

      if (this.dialog != null) {
         this.dialog.key(event);
         return true;
      }

      for (FxRows.Section section : this.sections) {
         if (section.capturesKeys()) {
            return section.key(event);
         }
      }

      for (FxRows.Section section : this.rightSections) {
         if (section.capturesKeys()) {
            return section.key(event);
         }
      }

      int key = event.key();
      if (!MenuShell.isEditorKey(key)) {
         this.editorKeyArmed = false;
         if (key == 41) {
            this.goUp();
            return true;
         } else {
            return super.keyPressed(event);
         }
      } else {
         if (MenuShell.heldEditorKey()) {
            return true;
         }

         this.editorKeyArmed = true;
         return true;
      }
   }

   public boolean keyReleased(KeyEvent event) {
      if (this.dialog == null && !MenuShell.closing()) {
         for (FxRows.Section section : this.sections) {
            if (section.keyUp(event)) {
               return true;
            }
         }

         for (FxRows.Section section : this.rightSections) {
            if (section.keyUp(event)) {
               return true;
            }
         }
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

      for (FxRows.Section section : this.sections) {
         if (section.typed(event.codepoint())) {
            this.editorKeyArmed = false;
            return true;
         }
      }

      for (FxRows.Section section : this.rightSections) {
         if (section.typed(event.codepoint())) {
            this.editorKeyArmed = false;
            return true;
         }
      }

      return super.charTyped(event);
   }

   public void tick() {
      MenuShell.tick();
   }

   public void onClose() {
      this.goUp();
   }

   public void removed() {
      this.blurRows();
      this.hold(false);
      Motion.down(false);
      if (this.world != null) {
         try {
            this.world.previewClosed();
         } catch (RuntimeException e) {
            CubeOnClientMod.LOGGER.debug("Preview could not be closed for {}", this.module.getName(), e);
         }

         LiveView.release();
      }

      MenuShell.dialogOpen(false);
      if (this.dialog != null) {
         this.dialog.close();
         this.dialog = null;
      }

      if (this.saveOnRelease) {
         this.save();
      }

      if (!MenuShell.changingPage()) {
         CubeOnClientMod.getInstance().getModuleManager().flushSave();
      }

      super.removed();
   }

   public boolean isPauseScreen() {
      return MenuShell.pausesGame();
   }
}
