package net.cubeonclient.hud.modules.impl.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.HudTextFormat;
import net.cubeonclient.hud.layout.ReadableHudLayout;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.render.RenderManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class PotionHUD extends Module {
   private final BooleanSetting hideVanillaIcons = this.register(new BooleanSetting("hide_vanilla_effect_icons", "Hide the vanilla potion effect icons", true));
   private final BooleanSetting showIcon = this.register(new BooleanSetting("show_icon", "Show effect icon", true));
   private final BooleanSetting showDuration = this.register(new BooleanSetting("show_duration", "Show remaining duration", true));
   private final BooleanSetting showAmplifier = this.register(new BooleanSetting("show_amplifier", "Show effect level", true));
   private final BooleanSetting showName = this.register(new BooleanSetting("show_name", "Show effect name", true));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final ColorSetting durationColor = this.register(new ColorSetting("duration_color", "Effect duration color", 255, 255, 255));
   private static final int ICON_SIZE = 18;
   private static final int MAX_ROWS = 6;
   private static final float STACK_GAP = 17.0F;
   private static final long BESIDE_BEAT_NANOS = 50000000L;
   private List<MobEffectInstance> sampleEffects;
   private final HudTextCache<List<MobEffectInstance>> liveCache = new HudTextCache<>();
   private final HudTextCache<PotionHUD.Layout> layoutCache = new HudTextCache<>();
   private int stackEdge;
   private int stackSignature;
   private int besideShift;
   private long besideAt;

   public boolean replacesVanillaIcons() {
      if (this.isEnabled() && this.hideVanillaIcons.getValue() && !RenderManager.debugScreenOpen()) {
         Screen screen = mc.gui.screen();
         if (screen instanceof ChatScreen && !ClientPreferences.flag("show_in_chat", true)) {
            return false;
         } else if (screen instanceof AbstractContainerScreen && !ClientPreferences.flag("show_in_inventory", true)) {
            return false;
         } else if (!this.showIcon.getValue() && (!this.showDuration.getValue() || this.durationColor.getRGB() >>> 24 == 0)) {
            return this.getHudAppearance().textColor() >>> 24 == 0
               ? false
               : this.showName.getValue() || this.showAmplifier.getValue() && this.live().stream().allMatch(effect -> effect.getAmplifier() > 0);
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public PotionHUD() {
      super("PotionHUD", "Shows active potion effects", Category.HUD);
      this.durationColor.visibleWhen(this.showDuration::isEnabled);
   }

   private List<MobEffectInstance> live() {
      return this.liveCache.get(false, this::readLive);
   }

   private List<MobEffectInstance> readLive() {
      if (mc.player == null) {
         return List.of();
      }

      List<MobEffectInstance> shown = new ArrayList<>(mc.player.getActiveEffects());
      shown.removeIf(effect -> !effect.showIcon());
      shown.sort(Comparator.reverseOrder());
      return shown;
   }

   private List<MobEffectInstance> sampleEffects() {
      if (this.sampleEffects == null) {
         this.sampleEffects = List.of(
            new MobEffectInstance(MobEffects.SLOWNESS, 1000, 1),
            new MobEffectInstance(MobEffects.HASTE, 2440, 6),
            new MobEffectInstance(MobEffects.MINING_FATIGUE, 8440, 12),
            new MobEffectInstance(MobEffects.STRENGTH, 12440, 6),
            new MobEffectInstance(MobEffects.INSTANT_HEALTH, 45440, 17)
         );
      }

      return this.sampleEffects;
   }

   private PotionHUD.Layout layout() {
      return this.layoutCache.get(this.isHudSample(), this::buildLayout);
   }

   private PotionHUD.Layout buildLayout() {
      List<MobEffectInstance> all = this.isHudSample() ? this.sampleEffects() : this.live();
      PotionHUD.Layout layout = new PotionHUD.Layout();
      layout.icons = this.showIcon.getValue();
      layout.durations = this.showDuration.getValue();
      layout.rowHeight = Math.max(layout.icons ? 18 : 0, layout.durations ? 20 : 9) + 4;
      int full = all.size() > 6 ? 5 : all.size();
      int width = 0;

      for (int i = 0; i < full; i++) {
         MobEffectInstance effect = all.get(i);
         String name = this.name(effect);
         String time = layout.durations ? HudTextFormat.duration(effect.getDuration()) : "";
         layout.effects.add(effect);
         layout.names.add(name);
         layout.times.add(time);
         width = Math.max(width, Math.max(mc.font.width(name), mc.font.width(time)));
      }

      if (all.size() > full) {
         layout.more = "+" + (all.size() - full) + " more";
         width = Math.max(width, mc.font.width(layout.more));
      }

      int rows = full + (layout.more.isEmpty() ? 0 : 1);
      layout.width = width + (layout.icons ? 22 : 0) + 10;
      layout.height = Math.max(1, rows) * layout.rowHeight + 4;
      return layout;
   }

   @Override
   public boolean hasHudContent() {
      return this.isHudPreview() || !this.live().isEmpty();
   }

   @Override
   protected boolean hasLiveHudContent() {
      return !this.live().isEmpty();
   }

   private String name(MobEffectInstance effect) {
      String name = this.showName.getValue() ? ((MobEffect)effect.getEffect().value()).getDisplayName().getString() : "";
      if (this.showAmplifier.getValue() && effect.getAmplifier() > 0) {
         name = name + (name.isEmpty() ? "" : " ") + HudTextFormat.roman(effect.getAmplifier() + 1);
      }

      return name;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      PotionHUD.Layout layout = this.layout();
      if (!layout.effects.isEmpty()) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         if (this.background.getValue()) {
            this.drawHudPanel(graphics, x - 5, y - 4, layout.width, layout.height);
         }

         int rowY = y;
         int textX = x + (layout.icons ? 22 : 0);

         for (int i = 0; i < layout.effects.size(); i++) {
            if (layout.icons) {
               graphics.blitSprite(
                  RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(layout.effects.get(i).getEffect()), x, rowY + (layout.rowHeight - 4 - 18) / 2, 18, 18
               );
            }

            this.drawHudLabel(graphics, layout.names.get(i), textX, rowY, this.getHudAppearance().textColor());
            if (layout.durations) {
               this.drawHudLabel(graphics, layout.times.get(i), textX, rowY + 11, this.durationColor.getRGB());
            }

            rowY += layout.rowHeight;
         }

         if (!layout.more.isEmpty()) {
            this.drawHudLabel(graphics, layout.more, textX, rowY + (layout.rowHeight - 4 - 9) / 2, this.getHudAppearance().textColor());
         }

         graphics.pose().popMatrix();
      }
   }

   @Override
   public int getHudWidth() {
      return this.layout().width;
   }

   @Override
   public int getHudHeight() {
      return this.layout().height;
   }

   @Override
   public float getHudScale() {
      return !this.isHudPreviewPanel() && this.usesDefaultHudScale() && this.hasViewport()
         ? Math.max(0.01F, ReadableHudLayout.referenceScale(this.getName()) * ReadableHudLayout.viewportScale(this.viewportWidth(), this.viewportHeight()))
         : super.getHudScale();
   }

   @Override
   protected int[] defaultPoint() {
      int[] point = super.defaultPoint();
      float scale = this.getHudScale();
      int boxLeft = point[0] - (int)Math.ceil(this.getHudOffsetX() * scale);
      int boxTop = point[1] - (int)Math.ceil(this.getHudOffsetY() * scale);
      int shift = this.besideStack(boxLeft, boxTop);
      if (shift > 0) {
         int boxWidth = (int)Math.ceil(this.getHudVisibleWidth() * scale);
         point[0] += Math.min(shift, Math.max(0, this.viewportWidth() - boxLeft - boxWidth));
      }

      return point;
   }

   private int besideStack(int boxLeft, int boxTop) {
      long now = System.nanoTime();
      if (this.besideAt != 0L && now - this.besideAt < 50000000L) {
         return this.besideShift;
      }

      this.besideAt = now;
      this.besideShift = 0;
      ModuleManager manager = ModuleManager.getInstance();
      if (manager == null) {
         return 0;
      }

      int gap = Math.round(17.0F * Math.min(this.viewportWidth() / 1920.0F, this.viewportHeight() / 1080.0F));
      List<Module> hud = manager.getModulesByCategory(Category.HUD);
      int signature = this.viewportWidth() * 31 + this.viewportHeight();
      int pending = 0;

      for (Module module : hud) {
         if (stacked(module)) {
            signature = signature * 31 + module.getName().hashCode();
            if (HudStack.y(module) == null) {
               pending += module.getHudBounds()[3] + gap;
            }
         }
      }

      if (signature != this.stackSignature) {
         this.stackSignature = signature;
         this.stackEdge = 0;
      }

      for (Module module : hud) {
         if (stacked(module) && HudStack.y(module) != null) {
            int[] box = module.getHudBounds();
            if (box[1] + box[3] + pending + gap > boxTop) {
               this.stackEdge = Math.max(this.stackEdge, box[0] + box[2]);
            }
         }
      }

      if (this.stackEdge > 0) {
         this.besideShift = Math.max(0, this.stackEdge + gap - boxLeft);
      }

      return this.besideShift;
   }

   private static boolean stacked(Module module) {
      return module.isEnabled() && HudStack.contains(module.getName()) && module.usesDefaultHudPosition();
   }

   private static final class Layout {
      final List<MobEffectInstance> effects = new ArrayList<>();
      final List<String> names = new ArrayList<>();
      final List<String> times = new ArrayList<>();
      String more = "";
      boolean icons;
      boolean durations;
      int rowHeight;
      int width;
      int height;
   }
}
