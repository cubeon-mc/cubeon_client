package net.cubeonclient.hud.modules.impl.movement;

import java.util.ArrayList;
import java.util.List;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.layout.HudAppearance;
import net.cubeonclient.hud.layout.ReadableHudLayout;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.player.ToggleSneak;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.cubeonclient.hud.render.RenderManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public class SprintModule extends Module {
   private static SprintModule instance;
   private static final String SPRINT_TOGGLED = "[Sprinting (toggled)]";
   private static final String SPRINT_HELD = "[Sprinting (key held)]";
   private static final String SPRINT_VANILLA = "[Sprinting (vanilla)]";
   private static final String SNEAK_TOGGLED = "[Sneaking (toggled)]";
   private static final String SNEAK_HELD = "[Sneaking (key held)]";
   private static final String FLYING = "[Flying]";
   private static final long FADE_NANOS = 120000000L;
   private static final long SNAP_GAP_NANOS = 500000000L;
   private static final int CROSSHAIR_CLEARANCE = 16;
   private static final int EDITOR_BUTTONS_CLEARANCE = 150;
   private static final int ACTION_BAR_CLEARANCE = 76;
   private static final int EDITOR_BUTTONS_END = 120;
   private static final int DISPLAY_GAP = 4;
   private static final String[] LOWER_MIDDLE = new String[]{"ComboCounter", "Saturation", "Biome"};
   private final BooleanSetting keySwitch = this.register(
      new BooleanSetting("sprint_key_turns_it_off_and_on", "Each press of your sprint key turns Auto Sprint off or back on", false)
   );
   private final BooleanSetting showStatus = this.register(
      new BooleanSetting("show_status_text", "Show a small label that says why you are sprinting, sneaking or flying", true)
   );
   private final HudAppearance look;
   private String lastText;
   private float shown;
   private long lastFrameNanos;
   private boolean sprintToggled = true;
   private boolean wasKeyPressed;
   private boolean awaitRelease = true;

   public SprintModule() {
      super("Sprint", "Auto sprint when moving forward", Category.MOVEMENT);
      instance = this;
      List<Setting<?>> lookSettings = new ArrayList<>();
      this.look = new HudAppearance(lookSettings, "text_color", "background", "background_color", "opacity", true);

      for (Setting<?> setting : lookSettings) {
         this.register(setting);
      }

      this.look.visibleWhen(this.showStatus::getValue);
   }

   public static boolean filterSprint(boolean physical) {
      SprintModule module = instance;
      return module != null && module.isEnabled() ? module.apply(physical) : physical;
   }

   private boolean apply(boolean physical) {
      boolean tapped = false;

      while (mc.options.keySprint.consumeClick()) {
         tapped = true;
      }

      if ((Boolean)mc.options.toggleSprint().get()) {
         this.wasKeyPressed = physical;
         this.awaitRelease = false;
         return physical;
      }

      if (mc.gui.screen() != null) {
         this.awaitRelease = true;
         return physical;
      }

      if (!this.keySwitch.getValue()) {
         this.sprintToggled = true;
         this.wasKeyPressed = physical;
         return physical || mc.options.keyUp.isDown();
      }

      if (this.awaitRelease) {
         if (physical) {
            this.wasKeyPressed = true;
            return true;
         }

         this.awaitRelease = false;
      }

      if (!this.wasKeyPressed && (physical || tapped)) {
         this.sprintToggled = !this.sprintToggled;
      }

      this.wasKeyPressed = physical;
      return physical || this.sprintToggled && mc.options.keyUp.isDown();
   }

   @Override
   protected void onEnable() {
      this.sprintToggled = true;
      this.wasKeyPressed = false;
      this.awaitRelease = true;
   }

   @Override
   public void onInputSuppressed() {
      this.awaitRelease = true;
   }

   private static String status() {
      LocalPlayer player = mc.player;
      if (player == null || mc.level == null) {
         return null;
      }

      if (player.getAbilities().flying) {
         return "[Flying]";
      }

      if (player.isCrouching() && player.isShiftKeyDown()) {
         return !ToggleSneak.holdsSneak() && !mc.options.toggleCrouch().get() ? "[Sneaking (key held)]" : "[Sneaking (toggled)]";
      }

      boolean sprinting = player.isSprinting();
      boolean waiting = !sprinting && mc.options.keyUp.isDown() && mc.gui.screen() == null && !player.isPassenger();
      if (!sprinting && !waiting) {
         return null;
      }

      if ((Boolean)mc.options.toggleSprint().get()) {
         return mc.options.keySprint.isDown() ? "[Sprinting (toggled)]" : (sprinting ? "[Sprinting (vanilla)]" : null);
      }

      SprintModule module = instance;
      if (module != null && module.isEnabled()) {
         if (!module.sprintToggled && module.keySwitch.getValue()) {
            return !sprinting && !mc.options.keySprint.isDown() ? null : "[Sprinting (vanilla)]";
         } else {
            return "[Sprinting (toggled)]";
         }
      } else if (mc.options.keySprint.isDown()) {
         return "[Sprinting (key held)]";
      } else {
         return sprinting ? "[Sprinting (vanilla)]" : null;
      }
   }

   private String label() {
      String status = status();
      if (status != null) {
         this.lastText = status;
         return status;
      } else {
         return !this.isHudPreview() && this.lastText != null ? this.lastText : this.sample();
      }
   }

   private String sample() {
      return !this.isEnabled() && ToggleSneak.isOn() ? "[Sneaking (toggled)]" : "[Sprinting (toggled)]";
   }

   @Override
   public boolean isHudVisible() {
      return this.showStatus.getValue();
   }

   @Override
   public boolean isHudPieceOn() {
      return this.showStatus.getValue() && (this.isEnabled() || ToggleSneak.isOn());
   }

   @Override
   public boolean isHudPieceShown() {
      return this.showStatus.getValue();
   }

   @Override
   public boolean setHudPieceShown(boolean shown) {
      this.showStatus.setValue(shown);
      return true;
   }

   @Override
   public String getHudPieceName() {
      return "Sprint and sneak label";
   }

   @Override
   public boolean hasHudContent() {
      return this.showStatus.getValue() && (this.isHudPreview() || status() != null);
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.showStatus.getValue()) {
         boolean preview = this.isHudPreview();
         if (preview || this.isInGame()) {
            String text = this.label();
            if (preview) {
               this.shown = 1.0F;
               this.lastFrameNanos = 0L;
            } else {
               boolean wanted = status() != null && !debugScreenShown();
               long now = System.nanoTime();
               float step = this.lastFrameNanos != 0L && now - this.lastFrameNanos <= 500000000L ? (float)(now - this.lastFrameNanos) / 1.2E8F : 1.0F;
               this.lastFrameNanos = now;
               this.shown = wanted ? Math.min(1.0F, this.shown + step) : Math.max(0.0F, this.shown - step);
               if (this.shown <= 0.02F) {
                  return;
               }
            }

            int x = this.getHudX();
            int y = this.getHudY();
            float scale = this.getHudScale();
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-x, -y);
            boolean fading = this.shown < 1.0F && !HudStack.fading();
            if (fading) {
               HudStack.setFade(this.shown);
            }

            try {
               if (this.look.background.getValue()) {
                  CubeOnUI.hudPanelColored(graphics, x - 6, y - 3, mc.font.width(text) + 12, 13, this.look.backgroundColor());
               }

               int color = this.look.textColor();
               if (color >>> 24 != 0) {
                  graphics.text(mc.font, text, x, y, color, this.look.shadow());
               }
            } finally {
               if (fading) {
                  HudStack.endFade();
               }

               graphics.pose().popMatrix();
            }
         }
      }
   }

   private static boolean debugScreenShown() {
      return RenderManager.debugScreenOpen();
   }

   @Override
   public int getHudWidth() {
      return mc.font.width(this.label()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }

   @Override
   protected int hudContentHeight(int paddedHeight) {
      return 9 + (this.look.shadow() ? 1 : 0);
   }

   @Override
   protected int hudPadX() {
      return 6;
   }

   @Override
   protected int hudPadY() {
      return 3;
   }

   @Override
   public float getHudScale() {
      return !this.isHudPreviewPanel() && this.usesDefaultHudScale() && this.hasViewport()
         ? Math.max(0.01F, ReadableHudLayout.referenceScale(this.getName()) * ReadableHudLayout.viewportScale(this.viewportWidth(), this.viewportHeight()))
         : super.getHudScale();
   }

   @Override
   protected int[] defaultPoint() {
      float scale = this.getHudScale();
      int width = (int)Math.ceil(this.getHudVisibleWidth() * scale);
      int height = (int)Math.ceil(this.getHudVisibleHeight() * scale);
      int[] point = ReadableHudLayout.position(this.getName(), this.viewportWidth(), this.viewportHeight(), width, height, this.vanillaScale());
      point[0] = Math.max(0, (this.viewportWidth() - width) / 2);
      int underCrosshair = this.viewportHeight() / 2
         + Math.max((int)Math.ceil(16.0F * this.vanillaScale()), (int)Math.ceil(150 * this.viewportHeight() / 1080.0F));
      int aboveActionBar = this.viewportHeight() - (int)Math.ceil(76.0F * this.vanillaScale()) - height;
      int underEditorButtons = this.viewportHeight() / 2
         + Math.max((int)Math.ceil(16.0F * this.vanillaScale()), (int)Math.ceil(120 * this.viewportHeight() / 1080.0F));
      int y = this.clearOfShownDisplays(point[0], Math.max(Math.max(point[1], underCrosshair), aboveActionBar), width, height, underEditorButtons);
      point[1] = Math.max(0, Math.min(y, this.viewportHeight() - height));
      point[0] += (int)Math.ceil(this.getHudOffsetX() * scale);
      point[1] += (int)Math.ceil(this.getHudOffsetY() * scale);
      return point;
   }

   private int clearOfShownDisplays(int x, int y, int width, int height, int highest) {
      ModuleManager modules = ModuleManager.getInstance();
      if (modules == null) {
         return y;
      }

      int gap = (int)Math.ceil(4 * this.viewportHeight() / 1080.0F);
      int at = y;

      for (int pass = 0; pass <= LOWER_MIDDLE.length; pass++) {
         boolean moved = false;

         for (String name : LOWER_MIDDLE) {
            Module other = modules.getModule(name);
            if (other != null && other != this && other.isEnabled()) {
               int[] box = other.getHudBounds();
               if (x < box[0] + box[2] && box[0] < x + width && at < box[1] + box[3] + gap && box[1] - gap < at + height) {
                  at = box[1] - gap - height;
                  moved = true;
               }
            }
         }

         if (!moved) {
            return at;
         }

         if (at < highest) {
            return y;
         }
      }

      return y;
   }
}
