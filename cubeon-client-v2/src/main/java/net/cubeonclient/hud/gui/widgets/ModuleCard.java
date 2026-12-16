package net.cubeonclient.hud.gui.widgets;

import java.util.Locale;
import java.util.function.Consumer;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.render.AnimationUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public class ModuleCard {
   private static final int BUTTON_H = 43;
   private static final int GEAR_SIZE = 43;
   private static final int GAP = 14;
   private static final int SIDE_PAD = 17;
   private static final int BOTTOM_PAD = 17;
   private static final float MATERIAL_SYMBOL_Y_OFFSET = 2.5F;
   public static final int CARD_HEIGHT = 186;
   public static final int CARD_WIDTH = 232;
   private final Module module;
   private int x;
   private int y;
   private int width;
   private int height;
   private final Consumer<Module> onToggle;
   private final Consumer<Module> onSettings;
   private float hoverProgress;
   private boolean settingsHovered;
   private long lastUpdate = System.currentTimeMillis();

   public ModuleCard(Module module, int x, int y, int width, int height, Consumer<Module> onToggle, Consumer<Module> onSettings) {
      this.module = module;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.onToggle = onToggle;
      this.onSettings = onSettings;
   }

   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      Minecraft mc = Minecraft.getInstance();
      boolean hovered = this.contains(mouseX, mouseY);
      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastUpdate) / 1000.0F;
      this.lastUpdate = now;
      this.hoverProgress = AnimationUtils.smoothDelta(this.hoverProgress, hovered ? 1.0F : 0.0F, 0.28F, delta * 60.0F);
      int cardColor = CubeOnUI.blend(Fx.CARD, Fx.CARD_HOVER, this.hoverProgress);
      Fx.box(graphics, this.x, this.y, this.width, this.height, 10, cardColor,
            CubeOnUI.blend(Fx.CARD_BORDER, Fx.alpha(Fx.BAR_BORDER, 102), this.hoverProgress));
      if (this.module.isEnabled()) {
         Fx.round(graphics, this.x + 9, this.y + 3, this.width - 18, 2, 1, CubeOnUI.withAlpha(0xFF46BA34, 210));
      }

      this.drawTitle(graphics, mc);
      this.drawIcon(graphics);
      this.drawActions(graphics, mc, mouseX, mouseY);
   }

   private void drawTitle(GuiGraphicsExtractor graphics, Minecraft mc) {
      String name = this.module.getDisplayName();
      int titleX = this.x + 17;
      int titleY = this.y + 15;
      int maxTitleWidth = this.width - 34;
      float titleScale = CubeOnFonts.titleScale();
      graphics.pose().pushMatrix();
      graphics.pose().translate(titleX, titleY);
      graphics.pose().scale(titleScale, titleScale);
      graphics.pose().translate(-titleX, -titleY);
      graphics.text(
         mc.font,
         CubeOnFonts.title(this.fit(mc, name, Math.round(maxTitleWidth / titleScale))),
         titleX,
         titleY,
         this.module.isEnabled() ? -1 : -2236963,
         false
      );
      graphics.pose().popMatrix();
   }

   private void drawIcon(GuiGraphicsExtractor graphics) {
      int iconSize = Math.min(60, Math.max(44, this.width / 5));
      int iconX = this.x + this.width / 2 - iconSize / 2;
      int iconY = this.y + 39;
      graphics.blit(
         RenderPipelines.GUI_TEXTURED,
         CubeOnUI.icon(this.module),
         iconX,
         iconY,
         0.0F,
         0.0F,
         iconSize,
         iconSize,
         iconSize,
         iconSize,
         CubeOnUI.withAlpha(-1, this.module.isEnabled() ? 245 : 145)
      );
   }

   private void drawActions(GuiGraphicsExtractor graphics, Minecraft mc, int mouseX, int mouseY) {
      int actionY = this.y + this.height - 17 - 43;
      int gearX = this.x + 17;
      int toggleX = gearX + 43 + 14;
      int toggleW = this.width - 34 - 43 - 14;
      int gearCenterY = actionY + 0;
      this.settingsHovered = mouseX >= gearX && mouseX <= gearX + 43 && mouseY >= gearCenterY && mouseY <= gearCenterY + 43;
      CubeOnUI.squareRect(graphics, gearX, gearCenterY, 43, 43, 4, this.settingsHovered ? Fx.BAR_BORDER : Fx.CHIP);
      this.drawCenteredMaterialSymbol(graphics, mc, "\ue8b8", gearX + 21, gearCenterY + 21 + 2, 1.7F, this.settingsHovered ? -1 : -6052957);
      boolean toggleHovered = mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= actionY && mouseY <= actionY + 43;
      int toggleColor;
      if (this.module.isEnabled()) {
         toggleColor = toggleHovered ? Fx.ACCENT_BUTTON_HOVER : Fx.ACCENT_BUTTON;
      } else {
         toggleColor = toggleHovered ? Fx.BAR_BORDER : Fx.CHIP;
      }

      CubeOnUI.squareRect(graphics, toggleX, actionY, toggleW, 43, 4, toggleColor);
      String label = this.module.isEnabled() ? "Enabled" : "Disabled";
      this.drawCenteredComponent(
         graphics, mc, CubeOnFonts.body(label), toggleX + toggleW / 2, actionY + 21, CubeOnFonts.bodyScale(), this.module.isEnabled() ? -1 : -2236963
      );
   }

   private void drawCenteredComponent(GuiGraphicsExtractor graphics, Minecraft mc, Component text, int centerX, int centerY, float scale, int color) {
      float textX = centerX - mc.font.width(text) * scale / 2.0F;
      float textY = centerY - 9.0F * scale / 2.0F;
      graphics.pose().pushMatrix();
      graphics.pose().translate(textX, textY);
      graphics.pose().scale(scale, scale);
      graphics.pose().translate(-textX, -textY);
      graphics.text(mc.font, text, Math.round(textX), Math.round(textY), color, false);
      graphics.pose().popMatrix();
   }

   private void drawCenteredMaterialSymbol(GuiGraphicsExtractor graphics, Minecraft mc, String symbol, int centerX, int centerY, float scale, int color) {
      int correctedCenterY = centerY + Math.round(2.5F * scale);
      this.drawCenteredComponent(graphics, mc, CubeOnFonts.filledMaterialSymbol(symbol), centerX, correctedCenterY, scale, color);
   }

   private boolean contains(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height;
   }

   private String fit(Minecraft mc, String text, int maxWidth) {
      if (mc.font.width(CubeOnFonts.title(text)) <= maxWidth) {
         return text;
      }

      String result = text;

      while (result.length() > 1 && mc.font.width(CubeOnFonts.title(result + "...")) > maxWidth) {
         result = result.substring(0, result.length() - 1);
      }

      return result + "...";
   }

   private String getKeyName(int keyCode) {
      return switch (keyCode) {
         case 32 -> "SPACE";
         case 256 -> "ESC";
         case 257 -> "ENTER";
         case 258 -> "TAB";
         case 259 -> "BACK";
         default -> keyCode >= 65 && keyCode <= 90
            ? String.valueOf((char)keyCode)
            : (keyCode >= 48 && keyCode <= 57 ? String.valueOf((char)keyCode) : (keyCode >= 290 && keyCode <= 301 ? "F" + (keyCode - 289) : "KEY" + keyCode));
      };
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      double mouseX = event.x();
      double mouseY = event.y();
      if (!this.contains(mouseX, mouseY)) {
         return false;
      } else if (event.button() == 1 && this.settingsHovered && this.onSettings != null) {
         this.onSettings.accept(this.module);
         return true;
      } else if (event.button() == 1 && this.module.isHotkeyOnly() && this.module.getKeyBinding() == 0 && this.onSettings != null) {
         this.onSettings.accept(this.module);
         return true;
      } else if (event.button() == 1 && this.onToggle != null) {
         this.onToggle.accept(this.module);
         return true;
      } else {
         return true;
      }
   }

   public void setY(int y) {
      this.y = y;
   }

   public void setX(int x) {
      this.x = x;
   }

   public void setSize(int width, int height) {
      this.width = width;
      this.height = height;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public int getY() {
      return this.y;
   }

   public Module getModule() {
      return this.module;
   }

   public boolean matchesSearch(String query) {
      if (query != null && !query.isEmpty()) {
         String lowerQuery = query.toLowerCase(Locale.ROOT);
         String lowerDisplayName = this.module.getDisplayName().toLowerCase(Locale.ROOT);
         return lowerDisplayName.contains(lowerQuery);
      } else {
         return true;
      }
   }
}
