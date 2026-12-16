package net.cubeonclient.hud.gui;

import com.mojang.blaze3d.platform.Window;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.cubeonclient.hud.layout.HudAlignment;
import net.cubeonclient.hud.layout.HudControls;
import net.cubeonclient.hud.layout.HudEditorLabel;
import net.cubeonclient.hud.layout.HudPanel;
import net.cubeonclient.hud.layout.HudTextFormat;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class CubeOnUI {
   public static final int OVERLAY = -1207367156;
   public static final int PANEL = Fx.CARD;
   public static final int PANEL_SOFT = Fx.CARD;
   public static final int CARD = Fx.CARD;
   public static final int CARD_HOVER = Fx.CARD_HOVER;
   public static final int BUTTON = Fx.CHIP;
   public static final int BUTTON_HOVER = Fx.BAR_BORDER;
   public static final int RED = 0xFF46BA34;
   public static final int RED_HOVER = 0xFF46BA34;
   public static final int GREEN = Fx.ACCENT_BUTTON;
   public static final int GREEN_HOVER = Fx.ACCENT_BUTTON_HOVER;
   public static final int GREEN_TEXT = -1;
   public static final int BORDER = Fx.CARD_BORDER;
   public static final int TEXT = -1;
   public static final int TEXT_SOFT = -2236963;
   public static final int TEXT_MUTED = -6052957;
   public static final int TEXT_DIM = -7697782;
   public static final int WHITE_ICON = -1;
   public static final int HUD_SURFACE = -1726605802;
   public static final int HUD_SURFACE_STRONG = -1726605802;
   public static final int HUD_BORDER = 1725422816;
   public static final int HUD_BORDER_SOFT = 1154997472;
   public static final int HUD_TEXT = -1;
   public static final int HUD_TEXT_MUTED = -1;
   private static final Map<String, String> ICONS = new HashMap<>();
   private static final Map<String, Identifier> ICON_CACHE = new HashMap<>();
   private static long iconFrame = Long.MIN_VALUE;
   private static int iconWindowW;
   private static int iconWindowH;
   private static float iconZoom;
   private static final int HUD_PRESSED = Fx.alpha(Fx.ACCENT_BUTTON_HOVER, 209);

   private CubeOnUI() {
   }

   private static void put(String moduleName, String fileName) {
      ICONS.put(moduleName, fileName);
   }

   public static Identifier icon(Module module) {
      long frame = Fx.nowNanos();
      if (frame != iconFrame) {
         iconFrame = frame;
         Window window = Minecraft.getInstance().getWindow();
         float zoom = Fx.menuZoom();
         if (window.getWidth() != iconWindowW || window.getHeight() != iconWindowH || zoom != iconZoom) {
            iconWindowW = window.getWidth();
            iconWindowH = window.getHeight();
            iconZoom = zoom;
            ICON_CACHE.clear();
         }
      }

      Identifier icon = ICON_CACHE.get(module.getName());
      if (icon == null) {
         String file = ICONS.getOrDefault(module.getName().toLowerCase(Locale.ROOT), "ui-scaling.png");
         icon = DisplaySpace.texture(Identifier.fromNamespaceAndPath("cubeon-client", "textures/gui/icons/" + file));
         ICON_CACHE.put(module.getName(), icon);
      }

      return icon;
   }

   public static int withAlpha(int color, int alpha) {
      return color & 16777215 | (alpha & 0xFF) << 24;
   }

   public static FormattedCharSequence hudTextColor(FormattedCharSequence text, int color) {
      return sink -> text.accept((index, style, codePoint) -> sink.accept(index, style.withColor(color & 16777215), codePoint));
   }

   public static int blend(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int aa = a >> 24 & 0xFF;
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >> 24 & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
   }

   public static void rect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
      graphics.fill(x, y, x + w, y + h, color);
   }

   public static void primaryButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean hovered) {
      Fx.accentButton(graphics, x, y, w, h, radiusFor(w, h), hovered);
   }

   private static int radiusFor(int w, int h) {
      return Math.max(0, Math.min(10, Math.min(w, h) / 3));
   }

   public static void button(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean primary, boolean hovered) {
      if (primary) {
         primaryButton(graphics, x, y, w, h, hovered);
      } else {
         Fx.plate(graphics, x, y, w, h, radiusFor(w, h), hovered ? 1.0F : 0.0F);
      }
   }

   public static void squareRect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int legacyInset, int color) {
      Fx.round(graphics, x, y, w, h, radiusFor(w, h), color);
   }

   public static void borderedSquareRect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int legacyInset, int fillColor, int borderColor) {
      squareRect(graphics, x, y, w, h, legacyInset, borderColor);
      if (w > 2 && h > 2) {
         squareRect(graphics, x + 1, y + 1, w - 2, h - 2, Math.max(0, legacyInset - 1), fillColor);
      }
   }

   public static void roundedRect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int radius, int color) {
      Fx.round(graphics, x, y, w, h, radius, color);
   }

   public static void outline(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
      graphics.fill(x, y, x + w, y + 1, color);
      graphics.fill(x, y + h - 1, x + w, y + h, color);
      graphics.fill(x, y, x + 1, y + h, color);
      graphics.fill(x + w - 1, y, x + w, y + h, color);
   }

   public static void roundedOutline(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int radius, int color) {
      int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
      graphics.fill(x + r, y, x + w - r, y + 1, color);
      graphics.fill(x + r, y + h - 1, x + w - r, y + h, color);
      graphics.fill(x, y + r, x + 1, y + h - r, color);
      graphics.fill(x + w - 1, y + r, x + w, y + h - r, color);

      for (int i = 0; i < r; i++) {
         int dx = r - i;
         graphics.fill(x + dx, y + i, x + dx + 1, y + i + 1, color);
         graphics.fill(x + w - dx - 1, y + i, x + w - dx, y + i + 1, color);
         graphics.fill(x + dx, y + h - i - 1, x + dx + 1, y + h - i, color);
         graphics.fill(x + w - dx - 1, y + h - i - 1, x + w - dx, y + h - i, color);
      }
   }

   public static void borderedRoundedRect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int radius, int fillColor, int borderColor) {
      roundedRect(graphics, x, y, w, h, radius, borderColor);
      if (w > 2 && h > 2) {
         roundedRect(graphics, x + 1, y + 1, w - 2, h - 2, Math.max(0, radius - 1), fillColor);
      }
   }

   public static void hudPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
      hudPanel(graphics, x, y, w, h, 153);
   }

   public static void hudPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int opacity) {
      hudPanelColored(graphics, x, y, w, h, withAlpha(-1726605802, opacity));
   }

   public static void hudPanelColored(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
      float guiScale = Minecraft.getInstance().getWindow().getGuiScale();
      float pixels = graphics.pose().m00() * guiScale;
      float originX = graphics.pose().m20() * guiScale;
      float originY = graphics.pose().m21() * guiScale;
      int[] bounds = HudPanel.pixelBounds(x, y, w, h, pixels, originX, originY, DisplaySpace.pixelScale());
      graphics.pose().pushMatrix();
      graphics.pose().identity().scale(1.0F / guiScale, 1.0F / guiScale);
      Fx.round(graphics, bounds[0], bounds[1], bounds[2], bounds[3], Math.max(2, Math.min(50, Math.round(HudPanel.RADIUS * pixels))), hudBoxColor(color));
      graphics.pose().popMatrix();
   }

   public static int hudBoxColor(int color) {
      // Legacy layouts used this color as an accent marker.
      if ((color & 0xFFFFFF) == 0xE98A1E) {
         return withAlpha(Fx.ACCENT_BUTTON_HOVER, Math.round(209 * (color >>> 24) / 255.0F));
      }

      if ((color & 16777215) != 1447446) {
         return color;
      }

      int alpha = color >>> 24;
      return withAlpha(-16777216, alpha == 153 ? 156 : alpha);
   }

   public static void hudSelection(GuiGraphicsExtractor graphics, int[] bounds, boolean selected, boolean hovered) {
      hudOutline(graphics, bounds, selected, hovered);
      if (selected) {
         hudHandles(graphics, bounds, 10);
      }
   }

   public static void hudOutline(GuiGraphicsExtractor graphics, int[] bounds, boolean selected, boolean hovered) {
      float pixels = graphics.pose().m00() * Minecraft.getInstance().getWindow().getGuiScale();
      graphics.pose().pushMatrix();
      graphics.pose().scale(1.0F / pixels, 1.0F / pixels);
      int[] physical = new int[]{
         Math.round(bounds[0] * pixels), Math.round(bounds[1] * pixels), Math.round(bounds[2] * pixels), Math.round(bounds[3] * pixels)
      };
      HudControls.selectionOutline((x, y, w, h, c) -> rect(graphics, x, y, w, h, c), physical, selected, hovered);
      graphics.pose().popMatrix();
   }

   public static void hudHandles(GuiGraphicsExtractor graphics, int[] bounds, int size) {
      HudControls.selectionHandles((x, y, w, h, c) -> rect(graphics, x, y, w, h, c), bounds, size);
   }

   public static void hudGuide(GuiGraphicsExtractor graphics, int position, boolean vertical, int extent) {
      float pixels = graphics.pose().m00() * Minecraft.getInstance().getWindow().getGuiScale();
      graphics.pose().pushMatrix();
      graphics.pose().scale(1.0F / pixels, 1.0F / pixels);
      int p = Math.round(position * pixels);
      int length = Math.round(extent * pixels);
      HudAlignment.drawGuide((x, y, w, h, c) -> rect(graphics, x, y, w, h, c), p, vertical, length);
      graphics.pose().popMatrix();
   }

   public static void hudPanelStrong(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
      hudPanel(graphics, x, y, w, h);
   }

   public static void hudEditorLabel(GuiGraphicsExtractor graphics, Font font, String name, HudEditorLabel label, int[] bounds, int[]... obstacles) {
      float scale = 1.5F;
      List<String> lines = HudEditorLabel.lines(name, Math.max(1, (int)(bounds[2] / scale)), font::width);
      int textWidth = 0;

      for (String line : lines) {
         textWidth = Math.max(textWidth, font.width(line));
      }

      int[] position = label.place(bounds, (int)Math.ceil((textWidth + 1) * scale), (int)Math.ceil(9 * lines.size() * scale), obstacles);
      if (position != null) {
         graphics.pose().pushMatrix();
         graphics.pose().translate(position[0], position[1]);
         graphics.pose().scale(scale, scale);

         for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), 0, i * 9, -1, true);
         }

         graphics.pose().popMatrix();
      }
   }

   public static void hudText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color, boolean shadow) {
      hudText(graphics, font, text, x, y, color, shadow, 153);
   }

   public static void hudText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color, boolean shadow, int opacity) {
      int cleanWidth = font.width(text.replaceAll("§.", ""));
      hudPanel(graphics, x - 5, y - 4, cleanWidth + 10, 17, opacity);
      graphics.text(font, HudTextFormat.white(text), x, y, color, shadow);
   }

   public static void hudTwoLine(GuiGraphicsExtractor graphics, Font font, String primary, String secondary, int x, int y, int primaryColor, int secondaryColor) {
      hudTwoLine(graphics, font, primary, secondary, x, y, primaryColor, secondaryColor, 153);
   }

   public static void hudTwoLine(
      GuiGraphicsExtractor graphics, Font font, String primary, String secondary, int x, int y, int primaryColor, int secondaryColor, int opacity
   ) {
      int width = Math.max(font.width(primary), font.width(secondary));
      hudPanel(graphics, x - 5, y - 4, width + 10, 28, opacity);
      graphics.text(font, HudTextFormat.white(primary), x, y, primaryColor, true);
      graphics.text(font, HudTextFormat.white(secondary), x, y + 11, secondaryColor, true);
   }

   static {
      put("armorhud", "armor-status.png");
      put("arraylist", "tablist.png");
      put("autogg", "toast-cpmtrpl.png");
      put("autotext", "autotext.png");
      put("biome", "horses.png");
      put("block overlay", "block-overlay-.png");
      put("chat", "custom-chat.png");
      put("clock", "stopwatch.png");
      put("combocounter", "combo-display.png");
      put("cosmetics", "playermodel.png");
      put("freelook", "playermodel.png");
      put("shulkerpreview", "pack-display.png");
      put("coordinates", "coordinates.png");
      put("cpscounter", "cps.png");
      put("crosshair", "crosshair.png");
      put("damageindicator", "damage-indicator.png");
      put("daycounter", "playtime.png");
      put("directionhud", "direction-.png");
      put("fps", "fps.png");
      put("fullbright", "brightness.png");
      put("guisettings", "ui-scaling.png");
      put("hitbox", "hitbox.png");
      put("keystrokes", "keystokes.png");
      put("memory", "system-resources.png");
      put("motion blur", "motion-blur.png");
      put("nametagicon", "playermodel.png");
      put("nobossbar", "hearts.png");
      put("nohurtcam", "hit-indicator.png");
      put("notifications", "toast-cpmtrpl.png");
      put("packdisplay", "pack-display.png");
      put("particles", "color-saturarion.png");
      put("pingdisplay", "ping.png");
      put("servertps", "server-adress.png");
      put("pingoverlay", "ping.png");
      put("potionhud", "potion.png");
      put("saturation", "saturation.png");
      put("scoreboardmod", "scoreboard.png");
      put("serverinfo", "server-adress.png");
      put("speedhud", "speed-meter.png");
      put("sprint", "toggle-sprint.png");
      put("timechanger", "nightmode.png");
      put("tnttimer", "tnt-timer.png");
      put("togglesneak", "toggle-sprint.png");
      put("toolwarning", "tooltips.png");
      put("waypoints", "direction-.png");
      put("zoom", "fov.png");
      put("lowfire", "low-fire.png");
      put("shield", "shield.png");
      put("smallitems", "ui-scaling.png");
      put("coloursaturation", "colour-saturation.png");
   }
}
