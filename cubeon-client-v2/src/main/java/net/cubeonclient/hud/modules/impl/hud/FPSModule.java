package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.performance.FastPulseMeasuredText;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class FPSModule extends Module {
   private final BooleanSetting showAverage = this.register(new BooleanSetting("show_average", "Show average FPS", false));
   private final BooleanSetting showMin = this.register(new BooleanSetting("show_min", "Show minimum FPS", false));
   private final ModeSetting colorMode = this.register(new ModeSetting("color_mode", "Color mode", "static", new String[]{"dynamic", "static"}));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private static final long WINDOW_NANOS = 5000000000L;
   private static final int MAX_FRAMES = 4096;
   private final long[] frameNanos = new long[4096];
   private int frameCount;
   private int nextFrame;
   private long windowNanos;
   private long lastFrameAt;
   private Object sampledLevel;
   private final HudTextCache<Component> text = new HudTextCache<>(100L);
   private final FastPulseMeasuredText<Component> measuredText = new FastPulseMeasuredText<>();
   private static FPSModule instance;

   private int textWidth(Component value) {
      return this.measuredText.width(value, mc.font, Language.getInstance(), FastPulseTextWidths.generation(), mc.font::width);
   }

   public FPSModule() {
      super("FPS", "Advanced FPS counter", Category.HUD);
      instance = this;
   }

   @Override
   protected void onEnable() {
      this.resetFrames();
   }

   private void resetFrames() {
      this.frameCount = 0;
      this.nextFrame = 0;
      this.windowNanos = 0L;
      this.lastFrameAt = 0L;
   }

   public static void onFrame() {
      FPSModule module = instance;
      if (module != null && module.isEnabled()) {
         module.recordFrame(System.nanoTime());
      }
   }

   public static void releaseLevel() {
      FPSModule module = instance;
      if (module != null) {
         module.sampledLevel = null;
      }
   }

   private void recordFrame(long now) {
      if (mc.level != this.sampledLevel) {
         this.sampledLevel = mc.level;
         this.resetFrames();
      }

      long last = this.lastFrameAt;
      this.lastFrameAt = now;
      if (last != 0L && now > last) {
         long took = now - last;
         if (this.frameCount == 4096) {
            this.windowNanos = this.windowNanos - this.frameNanos[this.nextFrame];
            this.frameCount--;
         }

         this.frameNanos[this.nextFrame] = took;
         this.nextFrame = (this.nextFrame + 1) % 4096;
         this.frameCount++;

         for (this.windowNanos += took; this.frameCount > 1 && this.windowNanos > 5000000000L; this.frameCount--) {
            this.windowNanos = this.windowNanos - this.frameNanos[(this.nextFrame - this.frameCount + 4096) % 4096];
         }
      }
   }

   private int averageFps() {
      return this.windowNanos <= 0L ? 0 : (int)Math.round(this.frameCount * 1.0E9 / this.windowNanos);
   }

   private int minimumFps() {
      long longest = 0L;

      for (int i = 1; i <= this.frameCount; i++) {
         longest = Math.max(longest, this.frameNanos[(this.nextFrame - i + 4096) % 4096]);
      }

      return longest <= 0L ? 0 : (int)(1000000000L / longest);
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         Component displayText = this.text();
         if (this.background.getValue()) {
            int width = this.textWidth(displayText);
            this.drawHudPanel(graphics, x - 6, y - 3, width + 12, 13);
         }

         this.drawHudLabel(graphics, displayText, x, y, this.getHudAppearance().textColor());
         graphics.pose().popMatrix();
      }
   }

   private Component text() {
      return this.classicText(this.isHudPreview());
   }

   public Component classicText(boolean preview) {
      boolean sample = preview && (!this.isInGame() || this.frameCount == 0);
      return this.text.get(sample, () -> this.buildDisplayText(sample));
   }

   private Component buildDisplayText(boolean sample) {
      int fps = sample ? 60 : mc.getFps();
      int color = this.colorMode.is("dynamic") ? (fps >= 60 ? ClientUi.ACCENT_HI : (fps >= 30 ? ClientUi.DIM : 0xFFFF5F5F)) : this.getHudAppearance().textColor();
      MutableComponent text = Component.empty()
         .append(Component.literal(String.valueOf(fps)).withStyle(Style.EMPTY.withColor(color & 16777215)))
         .append(Component.literal(" FPS").withStyle(Style.EMPTY.withColor(this.getHudAppearance().textColor() & 16777215)));
      if (this.showAverage.getValue() && (sample || this.frameCount > 0)) {
         text.append(
            Component.literal(" (Avg: " + (sample ? 60 : this.averageFps()) + ")")
               .withStyle(Style.EMPTY.withColor(this.getHudAppearance().textColor() & 16777215))
         );
      }

      if (this.showMin.getValue() && (sample || this.frameCount > 0)) {
         text.append(
            Component.literal(" (Min: " + (sample ? 60 : this.minimumFps()) + ")")
               .withStyle(Style.EMPTY.withColor(this.getHudAppearance().textColor() & 16777215))
         );
      }

      return text;
   }

   @Override
   public int getHudWidth() {
      return this.textWidth(this.text()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
