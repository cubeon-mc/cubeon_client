package net.cubeonclient.hud.modules.impl.utility;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ToolWarning extends Module {
   private final ModeSetting thresholdMode = this.register(
      new ModeSetting("threshold_mode", "How to calculate low durability", "percentage", new String[]{"percentage", "absolute"})
   );
   private final NumberSetting percentThreshold = this.register(new NumberSetting("percent_threshold", "Durability percentage threshold", 10.0, 1.0, 50.0, 1.0));
   private final NumberSetting absoluteThreshold = this.register(
      new NumberSetting("absolute_threshold", "Absolute durability threshold", 10.0, 1.0, 100.0, 1.0)
   );
   private final BooleanSetting showMainHand = this.register(new BooleanSetting("show_main_hand", "Warn for main hand item", true));
   private final BooleanSetting showOffHand = this.register(new BooleanSetting("show_off_hand", "Warn for off hand item", true));
   private final BooleanSetting showHelmet = this.register(new BooleanSetting("show_helmet", "Warn for helmet", true));
   private final BooleanSetting showChestplate = this.register(new BooleanSetting("show_chestplate", "Warn for chestplate", true));
   private final BooleanSetting showLeggings = this.register(new BooleanSetting("show_leggings", "Warn for leggings", true));
   private final BooleanSetting showBoots = this.register(new BooleanSetting("show_boots", "Warn for boots", true));
   private final BooleanSetting showIcon = this.register(new BooleanSetting("show_icon", "Show warning icon", true));
   private final BooleanSetting showItemName = this.register(new BooleanSetting("show_item_name", "Show item name", true));
   private final BooleanSetting showDurability = this.register(new BooleanSetting("show_durability", "Show remaining durability", true));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final BooleanSetting colorByDurability = this.register(
      new BooleanSetting("color_by_durability", "Use warning and critical durability colors", false)
   );
   private final ColorSetting warningColor = this.register(new ColorSetting("warning_color", "Warning text color", 255, 85, 85));
   private final ColorSetting criticalColor = this.register(new ColorSetting("critical_color", "Critical text color (< 5%)", 255, 0, 0));
   private final BooleanSetting soundAlert = this.register(new BooleanSetting("sound_alert", "Play sound alert", true));
   private final NumberSetting soundCooldown = this.register(new NumberSetting("sound_cooldown", "Seconds between sounds", 3.0, 1.0, 10.0, 0.5));
   private static final int HOTBAR = 9;
   private static final int OFF_HAND = 9;
   private static final int HEAD = 10;
   private static final int PLACES = 14;
   private static final long FADE_NANOS = 120000000L;
   private long lastSoundTime = 0L;
   private final Item[] soundedFor = new Item[14];
   private final Item[] lowNow = new Item[14];
   private List<ToolWarning.WarningEntry> cachedWarnings = new ArrayList<>();
   private List<ToolWarning.WarningEntry> shownWarnings = new ArrayList<>();
   private List<String> shownLines = new ArrayList<>();
   private int shownWidth;
   private float shown;
   private long lastFrameNanos;
   private boolean showingSamples;

   private List<ToolWarning.WarningEntry> sampleWarnings() {
      List<ToolWarning.WarningEntry> samples = new ArrayList<>();
      if (this.showMainHand.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Diamond Sword", 1, 0.1F));
      }

      if (this.showOffHand.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Shield", 1, 0.3F));
      }

      if (this.showHelmet.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Diamond Helmet", 1, 0.3F));
      }

      if (this.showChestplate.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Diamond Chestplate", 1, 0.2F));
      }

      if (this.showLeggings.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Diamond Leggings", 1, 0.2F));
      }

      if (this.showBoots.isEnabled()) {
         samples.add(new ToolWarning.WarningEntry("Diamond Boots", 1, 0.2F));
      }

      return samples;
   }

   public ToolWarning() {
      super("ToolWarning", "Warns when tools/armor are low durability", Category.HUD);
      this.percentThreshold.visibleWhen(() -> this.thresholdMode.is("percentage"));
      this.absoluteThreshold.visibleWhen(() -> this.thresholdMode.is("absolute"));
      this.warningColor.visibleWhen(this.colorByDurability::isEnabled);
      this.criticalColor.visibleWhen(this.colorByDurability::isEnabled);
      this.soundCooldown.visibleWhen(this.soundAlert::isEnabled);
   }

   @Override
   protected void onDisable() {
      this.cachedWarnings = new ArrayList<>();
      this.shown = 0.0F;
      Arrays.fill(this.soundedFor, null);
   }

   @Override
   public void onTick() {
      if (mc.player != null) {
         this.updateWarnings();
         if (!this.cachedWarnings.isEmpty()) {
            this.show(this.cachedWarnings);
         }
      }
   }

   private void show(List<ToolWarning.WarningEntry> warnings) {
      this.shownWarnings = warnings;
      this.shownLines = new ArrayList<>();
      this.shownWidth = 0;

      for (ToolWarning.WarningEntry entry : warnings) {
         String line = this.line(entry);
         this.shownLines.add(line);
         this.shownWidth = Math.max(this.shownWidth, mc.font.width(line));
      }
   }

   private String line(ToolWarning.WarningEntry entry) {
      StringBuilder text = new StringBuilder();
      if (this.showIcon.isEnabled()) {
         text.append("⚠ ");
      }

      if (this.showItemName.isEnabled()) {
         text.append(entry.name);
      }

      if (this.showDurability.isEnabled()) {
         if (this.showItemName.isEnabled()) {
            text.append(": ");
         }

         text.append(entry.durability);
         if (this.thresholdMode.is("percentage")) {
            text.append(" (").append(String.format(Locale.ROOT, "%.0f%%", entry.percent)).append(")");
         }
      }

      return text.toString();
   }

   @Override
   public boolean hasHudContent() {
      return this.isHudPreview() || this.isHudEditing() || !this.cachedWarnings.isEmpty() || this.shown > 0.02F;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudPreview() || this.isInGame() && mc.player != null) {
         if (this.isHudPreview()) {
            boolean real = this.isEnabled() && this.isInGame() && !this.cachedWarnings.isEmpty();
            this.show(real ? this.cachedWarnings : this.sampleWarnings());
            this.showingSamples = true;
            this.shown = 1.0F;
         } else {
            if (this.showingSamples) {
               this.showingSamples = false;
               this.show(this.cachedWarnings);
               this.shown = this.cachedWarnings.isEmpty() ? 0.0F : 1.0F;
            }

            long now = System.nanoTime();
            float step = this.lastFrameNanos == 0L ? 1.0F : Math.min(1.0F, (float)(now - this.lastFrameNanos) / 1.2E8F);
            this.lastFrameNanos = now;
            this.shown = this.cachedWarnings.isEmpty() ? Math.max(0.0F, this.shown - step) : Math.min(1.0F, this.shown + step);
         }

         if (!this.shownLines.isEmpty() && !(this.shown <= 0.02F)) {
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
               int lineY = y;
               if (this.background.isEnabled()) {
                  int height = this.shownLines.size() * 12 + 6;
                  this.drawHudPanel(graphics, x - 5, y - 4, this.shownWidth + 10, height);
               }

               for (int i = 0; i < this.shownLines.size(); i++) {
                  ToolWarning.WarningEntry entry = this.shownWarnings.get(i);
                  int color = this.colorByDurability.getValue()
                     ? (entry.percent <= 5.0F ? this.criticalColor : this.warningColor).getRGB()
                     : this.getHudAppearance().textColor();
                  this.drawHudLabel(graphics, this.shownLines.get(i), x, lineY, color);
                  lineY += 12;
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

   private void updateWarnings() {
      List<ToolWarning.WarningEntry> warnings = new ArrayList<>();
      Arrays.fill(this.lowNow, null);
      int held = mc.player.getInventory().getSelectedSlot();

      for (int place = 0; place < 9; place++) {
         this.checkItem(place == held ? warnings : null, place, this.showMainHand.isEnabled(), mc.player.getInventory().getItem(place));
      }

      this.checkItem(warnings, 9, this.showOffHand.isEnabled(), mc.player.getOffhandItem());
      this.checkItem(warnings, 10, this.showHelmet.isEnabled(), mc.player.getItemBySlot(EquipmentSlot.HEAD));
      this.checkItem(warnings, 11, this.showChestplate.isEnabled(), mc.player.getItemBySlot(EquipmentSlot.CHEST));
      this.checkItem(warnings, 12, this.showLeggings.isEnabled(), mc.player.getItemBySlot(EquipmentSlot.LEGS));
      this.checkItem(warnings, 13, this.showBoots.isEnabled(), mc.player.getItemBySlot(EquipmentSlot.FEET));
      this.cachedWarnings = warnings;
      boolean waiting = false;

      for (int place = 0; place < 14; place++) {
         if (this.lowNow[place] == null) {
            this.soundedFor[place] = null;
         } else if (this.lowNow[place] != this.soundedFor[place] && (place >= 9 || place == held)) {
            waiting = true;
         }
      }

      if (waiting) {
         long now = System.currentTimeMillis();
         boolean silent = !this.soundAlert.isEnabled();
         if (silent || !(now - this.lastSoundTime <= this.soundCooldown.getValue() * 1000.0)) {
            if (!silent) {
               mc.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), 0.5F, 0.5F);
               this.lastSoundTime = now;
            }

            for (int place = 0; place < 14; place++) {
               if (this.lowNow[place] != null && (place >= 9 || place == held)) {
                  this.soundedFor[place] = this.lowNow[place];
               }
            }
         }
      }
   }

   private void checkItem(List<ToolWarning.WarningEntry> warnings, int place, boolean watched, ItemStack stack) {
      if (watched && !stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
         int remaining = stack.getMaxDamage() - stack.getDamageValue();
         float percent = (float)remaining / stack.getMaxDamage() * 100.0F;
         boolean isLow;
         if (this.thresholdMode.is("percentage")) {
            isLow = percent <= this.percentThreshold.getValue();
         } else {
            isLow = remaining <= this.absoluteThreshold.getIntValue();
         }

         if (isLow) {
            this.lowNow[place] = stack.getItem();
            if (warnings != null) {
               warnings.add(new ToolWarning.WarningEntry(stack.getHoverName().getString(), remaining, percent));
            }
         }
      }
   }

   @Override
   public int getHudWidth() {
      if (this.isHudPreview() && this.shownLines.isEmpty()) {
         this.show(this.sampleWarnings());
      }

      return this.shownWidth > 0 ? this.shownWidth + 10 : 100;
   }

   @Override
   public int getHudHeight() {
      if (this.isHudPreview() && this.shownLines.isEmpty()) {
         this.show(this.sampleWarnings());
      }

      int count = this.shownLines.size();
      return count > 0 ? count * 12 + 6 : 18;
   }

   private static class WarningEntry {
      final String name;
      final int durability;
      final float percent;

      WarningEntry(String name, int durability, float percent) {
         this.name = name;
         this.durability = durability;
         this.percent = percent;
      }
   }
}
