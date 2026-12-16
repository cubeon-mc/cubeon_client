package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

public class ComboCounter extends Module {
   private final NumberSetting timeout = this.register(new NumberSetting("timeout", "Seconds before combo resets", 2.0, 1.0, 5.0, 0.5));
   private final BooleanSetting resetOnHit = this.register(new BooleanSetting("reset_on_damage", "Reset combo when taking damage", true));
   private final BooleanSetting showLabel = this.register(new BooleanSetting("show_label", "Show 'Combo' text", true));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final BooleanSetting colorByCombo = this.register(new BooleanSetting("color_by_combo", "Use colors for combo ranges", false));
   private final ColorSetting lowColor = this.register(new ColorSetting("low_color", "Color for low combos (1-4)", 255, 255, 255));
   private final ColorSetting midColor = this.register(new ColorSetting("mid_color", "Color for medium combos (5-9)", ClientUi.ACCENT));
   private final ColorSetting highColor = this.register(new ColorSetting("high_color", "Color for high combos (10+)", ClientUi.ACCENT_HI));
   private static final long CONFIRM_MILLIS = 600L;
   private int combo = 0;
   private long lastHitTime = 0L;
   private int lastPlayerHurtTime = 0;
   private int pendingTargetId = -1;
   private long pendingUntil;
   private static ComboCounter instance;
   private String comboText;
   private int comboTextNumber;
   private boolean comboTextLabel;

   public ComboCounter() {
      super("ComboCounter", "Displays consecutive hit combo", Category.HUD);
      instance = this;
      this.lowColor.visibleWhen(this.colorByCombo::isEnabled);
      this.midColor.visibleWhen(this.colorByCombo::isEnabled);
      this.highColor.visibleWhen(this.colorByCombo::isEnabled);
   }

   public static ComboCounter getInstance() {
      return instance;
   }

   @Override
   protected void onDisable() {
      this.combo = 0;
      this.pendingTargetId = -1;
   }

   @Override
   public void onTick() {
      if (this.isInGame() && mc.player != null) {
         long now = System.currentTimeMillis();
         if (this.pendingTargetId != -1 && now > this.pendingUntil) {
            this.pendingTargetId = -1;
         }

         long timeoutMs = (long)(this.timeout.getValue() * 1000.0);
         if (now - this.lastHitTime > timeoutMs) {
            this.combo = 0;
         }

         int hurtTime = mc.player.hurtTime;
         if (this.resetOnHit.isEnabled() && hurtTime > this.lastPlayerHurtTime) {
            this.combo = 0;
         }

         this.lastPlayerHurtTime = hurtTime;
      }
   }

   public void onHit(Entity target) {
      if (this.isEnabled() && this.isInGame()) {
         if (target instanceof LivingEntity && !(target instanceof ArmorStand)) {
            this.pendingTargetId = target.getId();
            this.pendingUntil = System.currentTimeMillis() + 600L;
         }
      }
   }

   public void onDamageEvent(int hurtId, int causeId, boolean plainDamage) {
      if (this.isEnabled() && mc.player != null) {
         if (hurtId == mc.player.getId()) {
            if (this.resetOnHit.isEnabled()) {
               this.combo = 0;
            }
         } else {
            long now = System.currentTimeMillis();
            if (hurtId == this.pendingTargetId && now <= this.pendingUntil) {
               if (causeId == mc.player.getId() || causeId < 0 && plainDamage) {
                  this.combo++;
                  this.lastHitTime = now;
                  this.pendingTargetId = -1;
               }
            }
         }
      }
   }

   @Override
   protected boolean hasLiveHudContent() {
      return this.combo > 0;
   }

   @Override
   public boolean hasHudContent() {
      return this.combo > 0 || this.isHudPreview() || this.isHudEditing();
   }

   private String text() {
      return this.text(this.isHudSample() ? 10 : this.combo);
   }

   private String text(int displayed) {
      boolean label = this.showLabel.isEnabled();
      if (this.comboText == null || displayed != this.comboTextNumber || label != this.comboTextLabel) {
         this.comboTextNumber = displayed;
         this.comboTextLabel = label;
         this.comboText = label ? "Combo: " + displayed : String.valueOf(displayed);
      }

      return this.comboText;
   }

   public String classicText(boolean preview) {
      return this.combo == 0 && !preview ? "" : this.text(this.classicCount(preview));
   }

   public int classicColor(boolean preview) {
      int displayed = this.classicCount(preview);
      return this.colorByCombo.getValue()
         ? (displayed >= 10 ? this.highColor : (displayed >= 5 ? this.midColor : this.lowColor)).getRGB()
         : this.getHudAppearance().textColor();
   }

   private int classicCount(boolean preview) {
      return preview && this.combo == 0 ? 10 : this.combo;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudPreview() || this.isInGame() && (this.combo != 0 || this.isHudEditing())) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         int displayed = this.isHudSample() ? 10 : this.combo;
         String text = this.text();
         int textWidth = mc.font.width(text);
         if (this.background.isEnabled()) {
            int bgWidth = textWidth + 12;
            int bgHeight = 13;
            this.drawHudPanel(graphics, x - 6, y - 3, bgWidth, bgHeight);
         }

         int color = this.colorByCombo.getValue()
            ? (displayed >= 10 ? this.highColor : (displayed >= 5 ? this.midColor : this.lowColor)).getRGB()
            : this.getHudAppearance().textColor();
         this.drawHudLabel(graphics, text, x, y, color);
         graphics.pose().popMatrix();
      }
   }

   public int getCombo() {
      return this.combo;
   }

   public void resetCombo() {
      this.combo = 0;
   }

   @Override
   public int getHudWidth() {
      return mc.font.width(this.text()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
