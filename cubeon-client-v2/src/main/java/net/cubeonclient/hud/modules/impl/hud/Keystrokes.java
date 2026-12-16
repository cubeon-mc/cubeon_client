package net.cubeonclient.hud.modules.impl.hud;

import java.util.Arrays;
import java.util.Locale;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Keystrokes extends Module {
   private final NumberSetting keySize = this.register(new NumberSetting("key_size", "Size of each key", 22.0, 16.0, 40.0, 2.0));
   private final NumberSetting spacing = this.register(new NumberSetting("spacing", "Gap between keys", 2.0, 0.0, 10.0, 1.0));
   private final BooleanSetting showMouse = this.register(new BooleanSetting("show_mouse", "Show mouse buttons", true));
   private final BooleanSetting showSpace = this.register(new BooleanSetting("show_space", "Show spacebar", true));
   public static final int DEFAULT_PRESSED_COLOR = 0xFF295721;
   private final ColorSetting pressedColor = this.register(new ColorSetting("pressed_color", "Pressed key background color", DEFAULT_PRESSED_COLOR));
   private static final long RELEASE_FADE_NANOS = 120000000L;
   private final boolean[] held = new boolean[7];
   private final long[] releasedAt = new long[7];
   private final HudTextCache<String[]> labels = new HudTextCache<>(1000L);

   public Keystrokes() {
      super("Keystrokes", "Shows pressed keys visually", Category.HUD);
   }

   private String[] labels() {
      return this.labels.get(this.isHudSample(), this::buildLabels);
   }

   private String[] buildLabels() {
      return this.isHudSample()
         ? new String[]{"W", "A", "S", "D"}
         : new String[]{label(mc.options.keyUp), label(mc.options.keyLeft), label(mc.options.keyDown), label(mc.options.keyRight)};
   }

   private static String label(KeyMapping key) {
      String name = key.getTranslatedKeyMessage().getString().trim().toUpperCase(Locale.ROOT);
      if (name.length() <= 3) {
         return name;
      }

      if (name.indexOf(32) > 0) {
         StringBuilder initials = new StringBuilder();

         for (String word : name.split(" +")) {
            if (!word.isEmpty() && initials.length() < 3) {
               initials.append(word.charAt(0));
            }
         }

         return initials.toString();
      } else {
         return name.substring(0, 3);
      }
   }

   private float glow(int index, boolean pressed) {
      long now = System.nanoTime();
      if (pressed) {
         this.held[index] = true;
         return 1.0F;
      }

      if (this.held[index]) {
         this.held[index] = false;
         this.releasedAt[index] = now;
      }

      long since = now - this.releasedAt[index];
      return this.releasedAt[index] != 0L && since < 120000000L ? 1.0F - (float)since / 1.2E8F : 0.0F;
   }

   private void drawBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float glow) {
      if (glow >= 1.0F) {
         CubeOnUI.hudPanelColored(graphics, x, y, width, height, this.pressedColor.getRGB());
      } else {
         this.drawHudPanel(graphics, x, y, width, height);
         if (glow > 0.0F) {
            int color = this.pressedColor.getRGB();
            int alpha = Math.round((color >>> 24) * glow);
            CubeOnUI.hudPanelColored(graphics, x, y, width, height, alpha << 24 | color & 16777215);
         }
      }
   }

   @Override
   public void onInputSuppressed() {
      Arrays.fill(this.held, false);
      Arrays.fill(this.releasedAt, 0L);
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
         int size = this.keySize.getIntValue();
         int gap = this.spacing.getIntValue();
         boolean liveInput = !this.isHudSample() && GameplayInput.eligible();
         String[] names = this.labels();
         this.drawKey(graphics, x + size + gap, y, size, names[0], 0, mc.options.keyUp, liveInput);
         this.drawKey(graphics, x, y + size + gap, size, names[1], 1, mc.options.keyLeft, liveInput);
         this.drawKey(graphics, x + size + gap, y + size + gap, size, names[2], 2, mc.options.keyDown, liveInput);
         this.drawKey(graphics, x + (size + gap) * 2, y + size + gap, size, names[3], 3, mc.options.keyRight, liveInput);
         int currentY = y + (size + gap) * 2;
         if (this.showMouse.getValue()) {
            int rowWidth = size * 3 + gap * 2;
            int leftWidth = (rowWidth - gap) / 2;
            int rightWidth = rowWidth - gap - leftWidth;
            boolean lmb = liveInput && mc.mouseHandler.isLeftPressed();
            boolean rmb = liveInput && mc.mouseHandler.isRightPressed();
            this.drawKeyRect(graphics, x, currentY, leftWidth, size, "LMB", liveInput ? this.glow(4, lmb) : 0.0F);
            this.drawKeyRect(graphics, x + leftWidth + gap, currentY, rightWidth, size, "RMB", liveInput ? this.glow(5, rmb) : 0.0F);
            currentY += size + gap;
         }

         if (this.showSpace.getValue()) {
            int spaceWidth = size * 3 + gap * 2;
            this.drawKeyRect(graphics, x, currentY, spaceWidth, size / 2, "—", liveInput ? this.glow(6, mc.options.keyJump.isDown()) : 0.0F);
         }

         graphics.pose().popMatrix();
      }
   }

   private void drawKey(GuiGraphicsExtractor graphics, int x, int y, int size, String text, int index, KeyMapping key, boolean liveInput) {
      boolean pressed = this.isHudSample() && index == 0;
      this.drawBox(graphics, x, y, size, size, liveInput ? this.glow(index, key.isDown()) : (pressed ? 1.0F : 0.0F));
      text = mc.font.plainSubstrByWidth(text, size - 4);
      int textX = x + (size - mc.font.width(text)) / 2;
      int textY = y + (size - 8) / 2;
      this.drawHudLabel(graphics, text, textX, textY, this.getHudAppearance().textColor());
   }

   private void drawKeyRect(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String text, float glow) {
      this.drawBox(graphics, x, y, width, height, glow);
      text = mc.font.plainSubstrByWidth(text, width - 4);
      int textX = x + (width - mc.font.width(text)) / 2;
      int textY = y + (height - 8) / 2;
      this.drawHudLabel(graphics, text, textX, textY, this.getHudAppearance().textColor());
   }

   @Override
   public int getHudWidth() {
      int size = this.keySize.getIntValue();
      int gap = this.spacing.getIntValue();
      return size * 3 + gap * 2;
   }

   @Override
   public int getHudHeight() {
      int size = this.keySize.getIntValue();
      int gap = this.spacing.getIntValue();
      int height = (size + gap) * 2;
      if (this.showMouse.getValue()) {
         height += size + gap;
      }

      if (this.showSpace.getValue()) {
         height += size / 2;
      } else {
         height -= gap;
      }

      return height;
   }
}
