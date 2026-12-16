package net.cubeonclient.hud.modules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.gui.screens.HudEditorScreen;
import net.cubeonclient.hud.gui.screens.HudOverlayScreen;
import net.cubeonclient.hud.layout.HudAppearance;
import net.cubeonclient.hud.layout.HudPosition;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class Module extends HudPosition {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   protected static final Minecraft mc = Minecraft.getInstance();
   private final String name;
   private final String displayName;
   private final String description;
   private final Category category;
   private boolean enabled;
   private int keyBinding;
   private int keyModifiers;
   private boolean keyHeld;
   private final List<Setting<?>> settings = new ArrayList<>();
   private HudAppearance hudAppearance;
   private boolean appearanceInitialized;
   public static final float MIN_SCALE = 0.5F;
   public static final float DEFAULT_SCALE = 2.0F;
   public static final float MAX_SCALE = 10.0F;
   public static final int HUD_TEXT_PAD_X = 6;
   public static final int HUD_TEXT_PAD_Y = 3;
   public static final int HUD_TEXT_HEIGHT = 13;
   private static final int HUD_COORDINATES_PAD_Y = 5;
   private boolean drawsTextBox;

   public Module(String name, String description, Category category) {
      this(name, readableName(name), description, category);
   }

   public Module(String name, String displayName, String description, Category category) {
      this.name = name;
      this.displayName = displayName;
      this.description = description;
      this.category = category;
      this.enabled = false;
      this.keyBinding = 0;
      this.keyModifiers = 0;
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean enabled) {
      if (this.enabled != enabled) {
         this.enabled = enabled;
         if (enabled) {
            this.onEnable();
            LOGGER.debug("[{}] enabled", this.name);
         } else {
            this.onDisable();
            LOGGER.debug("[{}] disabled", this.name);
         }
      }
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

   protected <T extends Setting<?>> T register(T setting) {
      this.settings.add(setting);
      return setting;
   }

   public void onInputSuppressed() {
   }

   public void onTick() {
   }

   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
   }

   protected void sendMessage(String message) {
      if (mc.player != null) {
         mc.player.sendSystemMessage(Component.literal("§7[§bCubeOnClient§7] §f" + message));
      }
   }

   protected boolean isInGame() {
      return mc.player != null && mc.level != null;
   }

   @Override
   protected boolean hasHudBackground() {
      return this.getHudAppearance() != null
         ? this.hudAppearance.background.getValue()
         : !(this.getSetting("background") instanceof BooleanSetting background && !background.isEnabled());
   }

   @Override
   protected boolean isHudEditing() {
      return this.isHudVisible() && (mc.gui.screen() instanceof HudEditorScreen || mc.gui.screen() instanceof HudOverlayScreen);
   }

   @Override
   public String getName() {
      return this.name;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public String getDescription() {
      return this.description;
   }

   public Category getCategory() {
      return this.category;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public int getKeyBinding() {
      return this.keyBinding;
   }

   public int getKeyModifiers() {
      return this.keyModifiers;
   }

   public boolean isKeyHeld() {
      return this.keyHeld;
   }

   public List<Setting<?>> getSettings() {
      this.getHudAppearance();
      return Collections.unmodifiableList(this.settings);
   }

   public final HudAppearance getHudAppearance() {
      if (!this.appearanceInitialized) {
         this.hudAppearance = HudAppearance.forModule(this.name, this.settings);
         this.appearanceInitialized = true;
      }

      return this.hudAppearance;
   }

   protected final void drawHudPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
      if (this.getHudAppearance().background.getValue()) {
         CubeOnUI.hudPanelColored(graphics, x, y, width, height, this.hudAppearance.backgroundColor());
      }
   }

   protected final void drawHudText(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
      this.drawsTextBox = true;
      this.drawHudPanel(graphics, x - 6, y - 3, mc.font.width(text) + 12, 13);
      this.drawHudLabel(graphics, text, x, y, color);
   }

   protected final void drawHudLabel(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
      if (color >>> 24 != 0) {
         graphics.text(mc.font, text, x, y, color, this.getHudAppearance().shadow());
      }
   }

   protected final void drawHudLabel(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
      this.drawHudLabel(graphics, text.getVisualOrderText(), x, y, color);
   }

   protected final void drawHudLabel(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color) {
      if (color >>> 24 != 0) {
         graphics.text(mc.font, text, x, y, color, this.getHudAppearance().shadow());
      }
   }

   @Override
   protected int hudPadX() {
      return !this.drawsTextBox && !HudStack.textBox(this.name) ? super.hudPadX() : 6;
   }

   @Override
   protected int hudPadY() {
      if ("Coordinates".equals(this.name)) {
         return 5;
      } else {
         return !this.drawsTextBox && !HudStack.textBox(this.name) ? super.hudPadY() : 3;
      }
   }

   @Override
   protected int hudContentHeight(int paddedHeight) {
      return paddedHeight == 13 && (this.drawsTextBox || HudStack.textBox(this.name))
         ? 9 + (this.getHudAppearance().shadow() ? 1 : 0)
         : super.hudContentHeight(paddedHeight);
   }

   @Override
   protected boolean isHudStackItem() {
      return HudStack.contains(this.name);
   }

   @Override
   protected boolean modernHudLayout() {
      return true;
   }

   public boolean hasHudContent() {
      return true;
   }

   protected final boolean isHudSample() {
      return this.isHudPreview() && (!this.isInGame() || !this.hasLiveHudContent());
   }

   public final boolean showsHudSample() {
      return this.isHudSample();
   }

   protected boolean hasLiveHudContent() {
      return true;
   }

   @Override
   protected boolean hasViewport() {
      return mc != null && mc.getWindow() != null && mc.font != null;
   }

   @Override
   protected int viewportWidth() {
      return DisplaySpace.width();
   }

   @Override
   protected int viewportHeight() {
      return DisplaySpace.height();
   }

   @Override
   protected float vanillaScale() {
      return (float)this.viewportHeight() / mc.getWindow().getGuiScaledHeight();
   }

   @Override
   public int getHudX() {
      Integer stacked = this.isHudPreviewPanel() ? null : HudStack.x(this);
      return stacked != null ? stacked : super.getHudX();
   }

   @Override
   public int getHudY() {
      Integer stacked = this.isHudPreviewPanel() ? null : HudStack.y(this);
      return stacked != null ? stacked : super.getHudY();
   }

   @Override
   public int getHudWidth() {
      return 80;
   }

   @Override
   public int getHudHeight() {
      return 12;
   }

   public boolean isHudVisible() {
      return this.category == Category.HUD || this.getName().equals("ToolWarning") || this.getName().equals("Notifications");
   }

   public boolean isHudPieceOn() {
      return this.enabled;
   }

   public boolean isHudPieceShown() {
      return true;
   }

   public boolean setHudPieceShown(boolean shown) {
      return false;
   }

   public String getHudPieceName() {
      return this.getDisplayName();
   }

   public boolean isHotkeyOnly() {
      return false;
   }

   public void setKeyBinding(int keyBinding) {
      this.keyBinding = keyBinding;
   }

   public void setKeyBinding(int keyBinding, int modifiers) {
      this.keyBinding = keyBinding;
      this.keyModifiers = modifiers;
   }

   public void setKeyHeld(boolean keyHeld) {
      this.keyHeld = keyHeld;
   }

   private static String readableName(String name) {
      return switch (name) {
         case "ArmorHUD" -> "Armor Status";
         case "ArrayList" -> "Active Modules";
         case "CPSCounter" -> "CPS Counter";
         case "ComboCounter" -> "Combo Counter";
         case "DirectionHUD" -> "Direction";
         case "Memory" -> "Memory Usage";
         case "PackDisplay" -> "Resource Packs";
         case "PingDisplay" -> "Ping";
         case "ServerTPS" -> "Server TPS";
         case "PotionHUD" -> "Potion Effects";
         case "ServerInfo" -> "Server Address";
         case "SpeedHUD" -> "Speed";
         case "ToggleSneak" -> "Toggle Sneak";
         case "Crosshair" -> "Crosshair";
         case "DamageIndicator" -> "Damage Indicator";
         case "Fullbright" -> "Full Bright";
         case "Hitbox" -> "Hitboxes";
         case "NametagIcon" -> "Nametags";
         case "NoBossBar" -> "Hide Boss Bar";
         case "NoHurtCam" -> "Remove Hurt Shake";
         case "Particles" -> "Particle Effects";
         case "PingOverlay" -> "Tab Ping";
         case "ScoreboardMod" -> "Scoreboard";
         case "TimeChanger" -> "Time Changer";
         case "Sprint" -> "Auto Sprint";
         case "AutoGG" -> "Auto GG";
         case "AutoText" -> "Quick Messages";
         case "GUISettings" -> "Interface Settings";
         case "ToolWarning" -> "Durability Warning";
         default -> splitCamelCase(name);
      };
   }

   private static String splitCamelCase(String name) {
      String spaced = name.replace('_', ' ').replace('-', ' ').replaceAll("(?<=[a-z0-9])(?=[A-Z])", " ");
      return spaced.trim().isEmpty() ? name : spaced.trim();
   }

   public <T extends Setting<?>> T getSetting(String name) {
      for (Setting<?> setting : this.settings) {
         if (setting.getName().equalsIgnoreCase(name)) {
            return (T)setting;
         }
      }

      return null;
   }
}
