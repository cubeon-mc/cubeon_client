package net.cubeonclient.hud.gui;

import com.cubeon.client.ui.MenuLayout;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.RoundedHead;
import net.cubeonclient.hud.render.LiveViewPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.ResolvableProfile;

public final class Fx {
   public static final int PANEL = 0xFF0B0D0A;
   public static final int PANEL_BORDER = 0xFF242B1E;
   public static final int RAIL_LINE = 0xFF242B1E;
   public static final int RAIL_ACTIVE = 0xFF263A22;
   public static final int BAR = 0xFF131711;
   public static final int BAR_HOVER = 0xFF1A2015;
   public static final int BAR_BORDER = 0xFF39422F;
   public static final int CARD = 0xFF131711;
   public static final int CARD_HOVER = 0xFF1A2015;
   public static final int CARD_BORDER = 0xFF242B1E;
   public static final int ROWS = 0xFF131711;
   public static final int ROW_LINE = 0xFF242B1E;
   public static final int CHIP = 0xFF1A2015;
   public static final int CHIP_HOVER = 0xFF253020;
   public static final int FIELD = 0xEE0B0D0A;
   public static final int FIELD_BORDER = 0xFF39422F;
   public static final int TRACK = 0xFF39422F;
   public static final int TEXT = 0xFFDDF6D5;
   public static final int TEXT_SOFT = 0xFFC2D7BA;
   public static final int MUTED = 0xFF9DB394;
   public static final int MUTED_LIGHT = 0xFFC1D8B8;
   public static final int DIM = 0xFF77896C;
   public static final int WHITE = -1;
   public static final int ON_BORDER = 0xFF46BA34;
   public static final int GREEN = 0xFF46BA34;
   public static final int GREEN_HOVER = 0xFF5FD24B;
   public static final int ACCENT_BUTTON = 0xFF275623;
   public static final int ACCENT_BUTTON_HOVER = 0xFF3A742F;
   public static final int GLASS = 0xD90B0D0A;
   public static final int GLASS_HOVER = 0xED1A2015;
   public static final float DESIGN_W = 1600.0F;
   public static final float DESIGN_H = 900.0F;
   private static final String NS = "cubeon-client";
   private static final int MAX_RADIUS = 160;
   private static final Identifier[] CIRCLES = new Identifier[161];
   private static final Identifier[][] RINGS = new Identifier[3][161];
   private static final Identifier[] TOPS = new Identifier[161];
   private static final int MIN_ICON = 12;
   private static final int MIN_TEXT = 6;
   private static final int MAX_TEXT = 200;
   private static final Fx.GameFace[] GAME_SEMIBOLD = gameFaces(false);
   private static final Fx.GameFace[] GAME_BOLD = gameFaces(true);
   private static final Resource GAME_ICONS = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "material-symbols-rounded-filled"));
   private static final float GAME_ICON_SIZE = 11.0F;
   private static final float UI_SHRINK = 0.92F;
   private static final float BASELINE = 7.0F;
   private static final float CAP_HALF = 0.3635F;
   private static final float ICON_RISE = 0.4875F;
   public static final float CAPS_TRACKING = 0.06F;
   private static final float FALLBACK_SCALE = 0.104F;
   private static final float RING_TWO_FROM = 1.0F;
   private static float lastScale = 1.2F;
   public static final Identifier CUBEON_MARK = tex("cubeon-mark");
   public static final Identifier VERSION_ART = tex("wilderness-bound");
   public static final Identifier BRUSH = tex("brush");
   public static final Identifier BG_GLOW = tex("bg_glow");
   public static final Identifier HUE = tex("hue");
   public static final Identifier RAMP_WHITE = tex("ramp_white");
   private static final Identifier HM_T = tex("hm_t");
   private static final Identifier HM_B = tex("hm_b");
   private static final Identifier VM_L = tex("vm_l");
   private static final Identifier VM_R = tex("vm_r");
   private static final int[] SHADOW_RADII = new int[]{12, 14, 16, 18, 20, 24};
   private static final Identifier[] SHADOWS = new Identifier[SHADOW_RADII.length];
   private static boolean sizingMenu;
   private static long frameStart;
   private static long frameLength;
   private static long behind;
   private static final long MAX_STEP_NANOS = 25000000L;
   private static long frames;
   private static float popScale;
   private static float popX;
   private static float popY;
   private static final Map<UUID, ResolvableProfile> FACES;
   private static final int EDGE_PAD = 12;
   private static final float ON_THROUGH = 0.12F;
   private static final float ON_THROUGH_HOVER = 0.04F;
   public static final int PLATE = 0xE8131711;
   public static final int PLATE_HOT = 0xF1212A1C;
   public static final int PLATE_LINE = 0xFF39422F;
   public static final int PLATE_LINE_HOT = 0xFF6B8D5D;
   public static final int ROW_HOT = 0x3346BA34;
   private static final int PLATE_LIGHT = 9;
   public static final int GLASS_COVER = 240;
   public static final int GLASS_LINE = 0xFF39422F;
   public static final int GLASS_LINE_HOT = 0xFF6B8D5D;
   public static final int TITLE_FILL = 0xD3131711;
   public static final int TITLE_FILL_HOT = 0xEA263A22;
   public static final int TITLE_LINE = 0xFF39422F;
   public static final int TITLE_LINE_HOT = 0xFF6B8D5D;
   public static final int TITLE_TEXT = 0xFFDDF6D5;
   public static final int TITLE_ICON = 0xFF9DB394;
   private static final int BAR_LAYER = 0;
   private static final int BAR_LAYER_HOVER = 21;
   private static final int BAR_LINE = 35;
   private static final int BAR_LINE_HOVER = 42;
   private static final int SHEEN = 100663295;
   private static final int LIFT = 6;
   private static final int SWITCH_OFF = 0xA1131711;
   private static final int SWITCH_OFF_EDGE = 0xFF39422F;
   private static final int SWITCH_OFF_EDGE_HOVER = 0xFF6B8D5D;
   private static final int SWITCH_OFF_KNOB = -7828073;
   private static final int SWITCH_ON = -15243186;
   private static final int SWITCH_ON_EDGE = -13400726;
   private static final int SWITCH_ON_KNOB = -2301721;
   private static final Map<Object, Fx.Anim> ANIMS;
   private static final int SLIDER_TRACK = 855638016;
   private static final int SLIDER_FILL = GREEN;
   private static final int SLIDER_EDGE = CARD_BORDER;
   private static final int SLIDER_EDGE_HOVER = 872415231;
   private static final int SLIDER_KNOB = -2301721;
   private static final Map<Identifier, Identifier> ICON_PAIRS;
   private static final int LEFT = 0;
   private static final int CENTER = 1;
   private static final int RIGHT = 2;

   private Fx() {
   }

   private static Identifier tex(String name) {
      return Identifier.fromNamespaceAndPath("cubeon-client", "textures/gui/fx/" + name + ".png");
   }

   public static float designScale() {
      return MenuLayout.baseScale(DisplaySpace.width(), DisplaySpace.height()) * menuZoom();
   }

   static float menuZoom() {
      Screen screen = Minecraft.getInstance().gui.screen();
      boolean menu = MenuShell.isMenu(screen);
      if (!menu && !sizingMenu) {
         return 1.0F;
      }

      float wanted = (float)ClientPreferences.number("menu_scale", 1.2, 0.75, 1.2);
      return MenuLayout.zoom(DisplaySpace.width(), DisplaySpace.height(), wanted);
   }

   public static int designMouseX(double guiMouseX) {
      return Math.round(DisplaySpace.mouseX(guiMouseX) / designScale());
   }

   public static int designMouseY(double guiMouseY) {
      return Math.round(DisplaySpace.mouseY(guiMouseY) / designScale());
   }

   public static int designW() {
      return Math.round(DisplaySpace.width() / designScale());
   }

   public static int designH() {
      return Math.round(DisplaySpace.height() / designScale());
   }

   public static Fx.Canvas canvas(double guiMouseX, double guiMouseY) {
      return new Fx.Canvas(designScale(), designW(), designH(), designMouseX(guiMouseX), designMouseY(guiMouseY));
   }

   public static Fx.Canvas begin(GuiGraphicsExtractor g, double guiMouseX, double guiMouseY) {
      float s = designScale();
      DisplaySpace.push(g);
      g.pose().pushMatrix();
      g.pose().scale(s, s);
      new Fx.Dev(g);
      return new Fx.Canvas(s, designW(), designH(), designMouseX(guiMouseX), designMouseY(guiMouseY));
   }

   public static void end(GuiGraphicsExtractor g) {
      g.pose().popMatrix();
      DisplaySpace.pop(g);
   }

   static void menuSizes(BiConsumer<GuiGraphicsExtractor, Fx.Canvas> sizing) {
      float drewLast = lastScale;
      sizingMenu = true;

      try {
         GuiGraphicsExtractor g = new GuiGraphicsExtractor(Minecraft.getInstance(), new GuiRenderState(), 0, 0);
         Fx.Canvas c = begin(g, 0.0, 0.0);
         sizing.accept(g, c);
         end(g);
      } finally {
         sizingMenu = false;
         lastScale = drewLast;
      }
   }

   public static long frames() {
      return frames;
   }

   static void tick() {
      frames++;
      long now = System.nanoTime();
      if (frameStart != 0L) {
         long step = now - frameStart;
         frameLength = Math.max(1L, Math.min(250000000L, step));
         if (step > 25000000L) {
            behind += step - 25000000L;
         }
      }

      frameStart = now;
   }

   public static long nowNanos() {
      if (frameStart == 0L) {
         return System.nanoTime();
      } else {
         return System.nanoTime() - frameStart < 250000000L ? frameStart - behind : frameStart - behind + 25000000L;
      }
   }

   public static float frameSeconds() {
      return (float)frameLength / 1.0E9F;
   }

   static int[] menuTextPixels(float[] designPx) {
      TreeSet<Integer> sizes = new TreeSet<>();
      menuSizes((g, c) -> {
         float s = (new Fx.Dev(g)).s;

         for (float px : designPx) {
            sizes.add(textSize(px, s));
         }
      });
      int[] out = new int[sizes.size()];
      int i = 0;

      for (int size : sizes) {
         out[i++] = size;
      }

      return out;
   }

   public static void pop(GuiGraphicsExtractor g, float scale, float centerX, float centerY) {
      Fx.Dev d = new Fx.Dev(g);
      popX = d.tx + centerX * d.s;
      popY = d.ty + centerY * d.s;
      popScale = scale > 0.9995F ? 1.0F : Math.max(0.5F, scale);
   }

   public static void popEnd() {
      popScale = 1.0F;
   }

   public static void pixelSpace(GuiGraphicsExtractor g) {
      float gui = Minecraft.getInstance().getWindow().getGuiScale();
      g.pose().identity();
      if (popScale != 1.0F) {
         g.pose().translate(popX / gui, popY / gui).scale(popScale, popScale).translate(-popX / gui, -popY / gui);
      }

      g.pose().scale(1.0F / gui, 1.0F / gui);
   }

   private static float popped(float pixel, float center) {
      return popScale == 1.0F ? pixel : center + (pixel - center) * popScale;
   }

   public static void sync(GuiGraphicsExtractor g) {
      new Fx.Dev(g);
   }

   public static int[] pixels(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      Fx.Dev d = new Fx.Dev(g);
      return new int[]{d.x(x), d.y(y), d.x(x + w) - d.x(x), d.y(y + h) - d.y(y)};
   }

   static int cornerPixels(GuiGraphicsExtractor g, int radius, int pw, int ph) {
      return corner(Math.round(radius * (new Fx.Dev(g)).s), pw, ph);
   }

   static Identifier circlePicture(int r) {
      return CIRCLES[r];
   }

   static int linePixels(GuiGraphicsExtractor g) {
      return new Fx.Dev(g).hair();
   }

   static Identifier ringPicture(int r, int line) {
      int b = Math.max(1, Math.min(2, line));
      return r > b && r <= 160 ? RINGS[b][r] : null;
   }

   static List<Identifier> edgePictures() {
      return List.of(HM_T, HM_B, VM_L, VM_R);
   }

   public static void clip(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      Fx.Dev d = new Fx.Dev(g);
      int x0 = (int)Math.floor(popped(d.x(x), popX) / d.gui);
      int y0 = (int)Math.floor(popped(d.y(y), popY) / d.gui);
      int x1 = (int)Math.ceil(popped(d.x(x + w), popX) / d.gui);
      int y1 = (int)Math.ceil(popped(d.y(y + h), popY) / d.gui);
      g.pose().pushMatrix();
      g.pose().identity();
      g.enableScissor(x0, y0, Math.max(x0, x1), Math.max(y0, y1));
      g.pose().popMatrix();
   }

   public static void unclip(GuiGraphicsExtractor g) {
      g.disableScissor();
   }

   public static void scrollBegin(GuiGraphicsExtractor g, float offset) {
      Fx.Dev d = new Fx.Dev(g);
      g.pose().pushMatrix();
      g.pose().translate(0.0F, -Math.round(offset * d.s) / d.s);
   }

   public static void scrollEnd(GuiGraphicsExtractor g) {
      g.pose().popMatrix();
   }

   public static void face(GuiGraphicsExtractor g, UUID player, int x, int y, int size) {
      face(g, player, x, y, size, 1.0F);
   }

   public static void face(GuiGraphicsExtractor g, UUID player, int x, int y, int size, float alpha) {
      if (player != null) {
         Identifier skin = Minecraft.getInstance()
            .playerSkinRenderCache()
            .getOrDefault(FACES.computeIfAbsent(player, ResolvableProfile::createUnresolved))
            .playerSkin()
            .body()
            .texturePath();
         skinFace(g, skin, x, y, size, alpha);
      }
   }

   public static void skinFace(GuiGraphicsExtractor g, Identifier skin, int x, int y, int size, float alpha) {
      int tint = fade(-1, alpha);
      if (tint >>> 24 == 0) return;
      Fx.Dev d = new Fx.Dev(g);
      int x0 = d.x(x);
      int y0 = d.y(y);
      int slot = Math.max(8, d.x(x + size) - x0);
      int px = Math.max(8, (slot + 2) / 8 * 8);
      int inset = Math.floorDiv(slot - px, 2);
      d.enter(g);
      try {
         RoundedHead.drawSkin(px, (dx, dy, width, height, u, v, textureSize) -> g.blit(
            RenderPipelines.GUI_TEXTURED, skin, x0 + inset + dx, y0 + inset + dy, u, v,
            width, height, width, height, textureSize, textureSize, tint));
      } finally {
         d.leave(g);
      }
   }

   public static boolean in(int mx, int my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
      if (x1 > x0 && y1 > y0 && color >>> 24 != 0) {
         g.fill(x0, y0, x1, y1, color);
      }
   }

   public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int x1 = w == 1 ? x0 + d.hair() : Math.max(x0 + 1, d.x(x + w));
         int y1 = h == 1 ? y0 + d.hair() : Math.max(y0 + 1, d.y(y + h));
         d.enter(g);
         fill(g, x0, y0, x1, y1, color);
         d.leave(g);
      }
   }

   public static void gradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
      if (w > 0 && h > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int x1 = Math.max(x0 + 1, d.x(x + w));
         int y1 = Math.max(y0 + 1, d.y(y + h));
         d.enter(g);
         g.fillGradient(x0, y0, x1, y1, top, HudStack.fadedShape(bottom));
         d.leave(g);
      }
   }

   public static void stretched(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         d.enter(g);
         g.blit(RenderPipelines.GUI_TEXTURED, texture, x0, y0, 0.0F, 0.0F, pw, ph, pw, ph, color);
         d.leave(g);
      }
   }

   public static boolean itemsVisible() {
      return HudStack.faded(-16777216) >>> 24 >= 216;
   }

   private static int corner(int radius, int w, int h) {
      return Math.max(0, Math.min(Math.min(radius, 160), Math.min(w, h) / 2));
   }

   private static void pixelRound(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         int r = corner(radius, w, h);
         if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
         } else {
            Identifier t = CIRCLES[r];
            int d = r * 2;
            boolean thinAcross = h - d >= 1 && h - d <= 2;
            boolean thinDown = w - d >= 1 && w - d <= 2;
            if (!thinAcross || !thinDown && w != d) {
               if (thinAcross) {
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 0.0F, r, h, r, d, d, d, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, r, 0.0F, r, h, r, d, d, d, color);
                  fill(g, x + r, y, x + w - r, y + h, color);
               } else if (thinDown) {
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 0.0F, w, r, d, r, d, d, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0.0F, r, w, r, d, r, d, d, color);
                  fill(g, x, y + r, x + w, y + h - r, color);
               } else {
                  fill(g, x + r, y, x + w - r, y + r, color);
                  fill(g, x, y + r, x + w, y + h - r, color);
                  fill(g, x + r, y + h - r, x + w - r, y + h, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 0.0F, r, r, d, d, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, r, 0.0F, r, r, d, d, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0.0F, r, r, r, d, d, color);
                  g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + h - r, r, r, r, r, d, d, color);
               }
            } else {
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 0.0F, w, h, d, d, d, d, color);
            }
         }
      }
   }

   public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         d.enter(g);
         pixelRound(g, x0, y0, pw, ph, Math.round(radius * d.s), color);
         d.leave(g);
      }
   }

   private static int topLineThickness(int r) {
      return Math.max(2, Math.round(r * 3.0F / 14.0F));
   }

   public static void topLine(GuiGraphicsExtractor g, int x, int y, int w, int radius, int color) {
      if (w > 0 && color >>> 24 != 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int r = Math.max(1, Math.min(Math.min(Math.round(radius * d.s), 160), pw / 2));
         int t = topLineThickness(r);
         d.enter(g);

         for (int done = 0; done < t; done += 2) {
            edge(g, HM_T, 't', x0 + r, y0 + done, pw - r * 2, Math.min(2, t - done), color);
         }

         Identifier ends = TOPS[r];
         int h = Math.max(12, t);
         g.blit(RenderPipelines.GUI_TEXTURED, ends, x0, y0, 0.0F, 0.0F, r, h, r * 2, h, color);
         g.blit(RenderPipelines.GUI_TEXTURED, ends, x0 + pw - r, y0, r, 0.0F, r, h, r * 2, h, color);
         d.leave(g);
      }
   }

   public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border) {
      if (w > 0 && h > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         int r = Math.round(radius * d.s);
         int b = d.hair();
         d.enter(g);
         if (fill >>> 24 == 255 && border >>> 24 == 255) {
            pixelRound(g, x0, y0, pw, ph, r, border);
            pixelRound(g, x0 + b, y0 + b, pw - b * 2, ph - b * 2, Math.max(0, r - b), fill);
         } else {
            pixelRound(g, x0, y0, pw, ph, r, fill);
            pixelRing(g, x0, y0, pw, ph, r, b, border);
         }

         d.leave(g);
      }
   }

   public static void flat(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border) {
      flat(g, x, y, w, h, radius, fill, border, 0.0F);
   }

   public static void dashed(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         int b = Math.max(1, Math.min(2, d.hair()));
         int r = corner(Math.round(radius * d.s), pw, ph);
         int dash = Math.max(3, Math.round(5.0F * d.s));
         int gap = Math.max(2, Math.round(4.0F * d.s));
         d.enter(g);
         if (r > b) {
            Identifier t = RINGS[b][r];
            int across = r * 2;
            g.blit(RenderPipelines.GUI_TEXTURED, t, x0, y0, 0.0F, 0.0F, r, r, across, across, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x0 + pw - r, y0, r, 0.0F, r, r, across, across, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x0, y0 + ph - r, 0.0F, r, r, r, across, across, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x0 + pw - r, y0 + ph - r, r, r, r, r, across, across, color);
         } else {
            r = 0;
         }

         dashes(g, x0 + r, y0, pw - r * 2, b, true, dash, gap, color);
         dashes(g, x0 + r, y0 + ph - b, pw - r * 2, b, true, dash, gap, color);
         dashes(g, x0, y0 + r, ph - r * 2, b, false, dash, gap, color);
         dashes(g, x0 + pw - b, y0 + r, ph - r * 2, b, false, dash, gap, color);
         d.leave(g);
      }
   }

   private static void dashes(GuiGraphicsExtractor g, int x, int y, int length, int thick, boolean across, int dash, int gap, int color) {
      int count = (length - gap) / (dash + gap);
      if (count > 0) {
         int at = (length - count * dash - (count - 1) * gap) / 2;

         for (int i = 0; i < count; i++) {
            if (across) {
               fill(g, x + at, y, x + at + dash, y + thick, color);
            } else {
               fill(g, x, y + at, x + thick, y + at + dash, color);
            }

            at += dash + gap;
         }
      }
   }

   public static void press(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius) {
      round(g, x, y, w, h, radius, 335544320);
   }

   public static int pressed(int color) {
      return mix(color, color & 0xFF000000, 0.08F);
   }

   private static void edge(GuiGraphicsExtractor g, Identifier t, char side, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         int p = 12;
         switch (side) {
            case 'b':
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - p, 0.0F, 14 + h - p, w, p, w, 16, color);
               break;
            case 'l':
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 2 - w, 0.0F, p, h, 16, h, color);
               break;
            case 't':
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 2 - h, w, p, w, 16, color);
               break;
            default:
               g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - p, y, 14 + w - p, 0.0F, p, h, 16, h, color);
         }
      }
   }

   private static void pixelRing(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int thickness, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         int b = Math.max(1, Math.min(2, thickness));
         int r = corner(radius, w, h);
         if (r <= b) {
            edge(g, HM_T, 't', x, y, w, b, color);
            edge(g, HM_B, 'b', x, y + h - b, w, b, color);
            edge(g, VM_L, 'l', x, y + b, b, h - b * 2, color);
            edge(g, VM_R, 'r', x + w - b, y + b, b, h - b * 2, color);
         } else {
            edge(g, HM_T, 't', x + r, y, w - r * 2, b, color);
            edge(g, HM_B, 'b', x + r, y + h - b, w - r * 2, b, color);
            edge(g, VM_L, 'l', x, y + r, b, h - r * 2, color);
            edge(g, VM_R, 'r', x + w - b, y + r, b, h - r * 2, color);
            Identifier t = RINGS[b][r];
            int d = r * 2;
            g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0.0F, 0.0F, r, r, d, d, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, r, 0.0F, r, r, d, d, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0.0F, r, r, r, d, d, color);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + h - r, r, r, r, r, d, d, color);
         }
      }
   }

   public static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean hover, int border) {
      box(g, x, y, w, h, radius, hover ? CARD_HOVER : CARD, border);
   }

   public static void circle(GuiGraphicsExtractor g, int cx, int cy, int radius, int color) {
      Fx.Dev d = new Fx.Dev(g);
      int r = Math.max(1, Math.round(radius * d.s));
      int px = d.x(cx);
      int py = d.y(cy);
      d.enter(g);
      pixelRound(g, px - r, py - r, r * 2, r * 2, r, color);
      d.leave(g);
   }

   public static void shadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius) {
      if (w > 0 && h > 0) {
         int pick = shadowPick(radius);
         Identifier t = shadowAt(pick);
         int reach = SHADOW_RADII[pick] + 12;
         int cornerPx = (16 + reach) * 2;
         int mid = 16;
         int far = cornerPx + mid;
         int size = cornerPx * 2 + mid;
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         int outside = Math.max(1, Math.round(16.0F * d.s));
         int inside = Math.max(1, Math.min(Math.round(reach * d.s), Math.min(pw, ph) / 2));
         int c = outside + inside;
         d.enter(g);
         shadowPiece(g, t, x0 - outside, y0 - outside, c, c, 0, 0, cornerPx, cornerPx, size);
         shadowPiece(g, t, x0 + pw - inside, y0 - outside, c, c, far, 0, cornerPx, cornerPx, size);
         shadowPiece(g, t, x0 - outside, y0 + ph - inside, c, c, 0, far, cornerPx, cornerPx, size);
         shadowPiece(g, t, x0 + pw - inside, y0 + ph - inside, c, c, far, far, cornerPx, cornerPx, size);
         shadowPiece(g, t, x0 + inside, y0 - outside, pw - inside * 2, c, cornerPx, 0, mid, cornerPx, size);
         shadowPiece(g, t, x0 + inside, y0 + ph - inside, pw - inside * 2, c, cornerPx, far, mid, cornerPx, size);
         shadowPiece(g, t, x0 - outside, y0 + inside, c, ph - inside * 2, 0, cornerPx, cornerPx, mid, size);
         shadowPiece(g, t, x0 + pw - inside, y0 + inside, c, ph - inside * 2, far, cornerPx, cornerPx, mid, size);
         d.leave(g);
      }
   }

   private static int shadowPick(int radius) {
      int pick = 0;

      for (int i = 1; i < SHADOW_RADII.length; i++) {
         if (Math.abs(SHADOW_RADII[i] - radius) < Math.abs(SHADOW_RADII[pick] - radius)) {
            pick = i;
         }
      }

      return pick;
   }

   private static Identifier shadowAt(int pick) {
      if (SHADOWS[pick] == null) {
         SHADOWS[pick] = tex("shadow" + SHADOW_RADII[pick]);
      }

      return SHADOWS[pick];
   }

   static Identifier shadowPicture(int radius) {
      return shadowAt(shadowPick(radius));
   }

   private static void shadowPiece(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int u, int v, int rw, int rh, int size) {
      if (w > 0 && h > 0) {
         g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u, v, w, h, rw, rh, size, size, -1);
      }
   }

   public static void accentButton(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean hover) {
      accentButton(g, x, y, w, h, radius, hover ? 1.0F : 0.0F, 1.0F);
   }

   public static void accentButton(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float opacity) {
      int fill = mix(ACCENT_BUTTON, ACCENT_BUTTON_HOVER, hover);
      flat(g, x, y, w, h, radius, fade(fill, opacity), fade(GREEN, opacity));
   }

   private static void pixelRows(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int from, int to, int color) {
      if (to > from && color >>> 24 != 0) {
         if (r == 0) {
            g.fill(x, y + from, x + w, y + to, color);
         } else {
            Identifier t = CIRCLES[r];
            int across = r * 2;
            int capEnd = Math.min(to, r);
            if (capEnd > from) {
               fill(g, x + r, y + from, x + w - r, y + capEnd, color);
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + from, 0.0F, from, r, capEnd - from, across, across, color);
               g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + from, r, from, r, capEnd - from, across, across, color);
            }

            fill(g, x, y + Math.max(from, r), x + w, y + Math.min(to, h - r), color);
            int footStart = Math.max(from, h - r);
            if (to > footStart) {
               int row = r + footStart - (h - r);
               fill(g, x + r, y + footStart, x + w - r, y + to, color);
               g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + footStart, 0.0F, row, r, to - footStart, across, across, color);
               g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + footStart, r, row, r, to - footStart, across, across, color);
            }
         }
      }
   }

   public static void roundTwoTone(GuiGraphicsExtractor g, int x, int y, int w, int h, int split, float radius, int top, int bottom) {
      if (w > 0 && h > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         int upper = Math.max(0, Math.min(ph, d.y(y + split) - y0));
         int r = corner(Math.max(0, Math.round(radius * d.s)), pw, ph);
         d.enter(g);
         pixelRows(g, x0, y0, pw, ph, r, 0, upper, top);
         pixelRows(g, x0, y0, pw, ph, r, upper, ph, bottom);
         d.leave(g);
      }
   }

   public static int plateFill(float hover) {
      return mix(PLATE, PLATE_HOT, hover);
   }

   public static int plateLine(float hover) {
      return mix(PLATE_LINE, PLATE_LINE_HOT, hover);
   }

   public static void plate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover) {
      plate(g, x, y, w, h, radius, hover, 1.0F);
   }

   public static void plate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float strength) {
      plate(g, x, y, w, h, radius, hover, strength, plateLine(hover));
   }

   public static void plate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float strength, int line) {
      float k = Math.max(0.0F, Math.min(1.0F, strength));
      if (!(k < 0.005F)) {
         flat(g, x, y, w, h, radius, fade(plateFill(hover), k), fade(line, k), Math.max(0.0F, Math.min(1.0F, hover)) * k);
      }
   }

   public static int glass(int color) {
      return alpha(color, Math.round((color >>> 24 & 0xFF) * 240 / 255.0F));
   }

   public static void titlePlate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover) {
      float t = Math.max(0.0F, Math.min(1.0F, hover));
      flat(g, x, y, w, h, radius, mix(TITLE_FILL, TITLE_FILL_HOT, t), mix(TITLE_LINE, TITLE_LINE_HOT, t), 0.0F);
   }

   public static void titlePlate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float strength) {
      float k = Math.max(0.0F, Math.min(1.0F, strength));
      if (!(k < 0.005F)) {
         float t = Math.max(0.0F, Math.min(1.0F, hover));
         int fill = fade(mix(TITLE_FILL, TITLE_FILL_HOT, t), k);
         int line = fade(mix(TITLE_LINE, TITLE_LINE_HOT, t), k);
         flat(g, x, y, w, h, radius, fill, line, 0.0F);
      }
   }

   public static int glassLine(float hover) {
      return mix(GLASS_LINE, GLASS_LINE_HOT, hover);
   }

   public static void glassPlate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover) {
      glassPlate(g, x, y, w, h, radius, hover, 1.0F);
   }

   public static void glassPlate(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float strength) {
      float k = Math.max(0.0F, Math.min(1.0F, strength));
      if (!(k < 0.005F)) {
         flat(g, x, y, w, h, radius, fade(glass(plateFill(hover)), k), fade(glassLine(hover), k), Math.max(0.0F, Math.min(1.0F, hover)) * k);
      }
   }

   public static void flat(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border, float light) {
      int body = mix(fill, lighten(fill, 0.10F), Math.clamp(light, 0.0F, 1.0F));
      box(g, x, y, w, h, radius, body, border);
   }

   private static void pixelLeftLight(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int alpha) {
      if (w > 0 && h > 0 && alpha > 0) {
         int a = Math.min(255, alpha);
         int color = a << 24 | 16777215;
         int r = corner(radius, w, h);
         if (r == 0) {
            lightStrip(g, x, y, w, h, x, w, color);
         } else {
            Identifier t = CIRCLES[r];
            int d = r * 2;
            int leftColor = lightAt(a, 1.0F - r / (2.0F * w));
            int rightColor = lightAt(a, r / (2.0F * w));
            boolean thinAcross = h - d >= 1 && h - d <= 2;
            boolean thinDown = w - d >= 1 && w - d <= 2;
            if (!thinAcross || !thinDown && w != d) {
               if (thinAcross) {
                  cornerLight(g, t, x, y, 0.0F, 0.0F, r, h, r, d, d, leftColor);
                  cornerLight(g, t, x + w - r, y, r, 0.0F, r, h, r, d, d, rightColor);
                  lightStrip(g, x + r, y, w - d, h, x, w, color);
               } else if (thinDown) {
                  int middle = lightAt(a, 0.5F);
                  cornerLight(g, t, x, y, 0.0F, 0.0F, w, r, d, r, d, middle);
                  cornerLight(g, t, x, y + h - r, 0.0F, r, w, r, d, r, d, middle);
                  lightStrip(g, x, y + r, w, h - d, x, w, color);
               } else {
                  lightStrip(g, x + r, y, w - d, r, x, w, color);
                  lightStrip(g, x, y + r, w, h - d, x, w, color);
                  lightStrip(g, x + r, y + h - r, w - d, r, x, w, color);
                  cornerLight(g, t, x, y, 0.0F, 0.0F, r, r, r, r, d, leftColor);
                  cornerLight(g, t, x + w - r, y, r, 0.0F, r, r, r, r, d, rightColor);
                  cornerLight(g, t, x, y + h - r, 0.0F, r, r, r, r, r, d, leftColor);
                  cornerLight(g, t, x + w - r, y + h - r, r, r, r, r, r, r, d, rightColor);
               }
            } else {
               int lw = (w + 1) / 2;
               cornerLight(g, t, x, y, 0.0F, 0.0F, lw, h, r, d, d, lightAt(a, 0.75F));
               cornerLight(g, t, x + lw, y, r, 0.0F, w - lw, h, r, d, d, lightAt(a, 0.25F));
            }
         }
      }
   }

   private static int lightAt(int alpha, float share) {
      return Math.round(alpha * Math.max(0.0F, Math.min(1.0F, share))) << 24 | 16777215;
   }

   private static void lightStrip(GuiGraphicsExtractor g, int x, int y, int w, int h, int from, int across, int color) {
      if (w > 0 && h > 0) {
         g.blit(RenderPipelines.GUI_TEXTURED, RAMP_WHITE, x, y, x - from, 0.0F, w, h, across, h, color);
      }
   }

   private static void cornerLight(GuiGraphicsExtractor g, Identifier circle, int x, int y, float u, float v, int w, int h, int rw, int rh, int size, int color) {
      if (w > 0 && h > 0 && color >>> 24 != 0) {
         g.blit(RenderPipelines.GUI_TEXTURED, circle, x, y, u, v, w, h, rw, rh, size, size, color);
      }
   }

   public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover) {
      float u = Math.max(0.0F, Math.min(1.0F, hover));
      flat(g, x, y, w, h, radius, alpha(-1, Math.round(0.0F + 21.0F * u)), alpha(-1, Math.round(35.0F + 7.0F * u)));
   }

   public static void barButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
      bar(g, x, y, w, h, 14, hover ? 1.0F : 0.0F);
   }

   public static void lift(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius) {
      lift(g, x, y, w, h, radius, 1.0F);
   }

   public static void lift(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float strength) {
      float k = Math.max(0.0F, Math.min(1.0F, strength));
      int all = Math.round(6.0F * k);
      int mid = Math.round(5.0F * k) << 24 | 16777215;
      if (all > 0) {
         round(g, x, y, w, h, radius, all << 24 | 16777215);
      }

      if (mid >>> 24 != 0) {
         int half = h / 2;
         gradient(g, x + 1, y + 1, w - 2, half - 1, 16777215, mid);
         gradient(g, x + 1, y + half, w - 2, h - half - 1, mid, 16777215);
      }
   }

   public static void barButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean down) {
      barButton(g, x, y, w, h, hover);
      if (down) {
         press(g, x, y, w, h, 14);
      }
   }

   public static void chip(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean hover) {
      plate(g, x, y, w, h, radius, hover ? 1.0F : 0.0F);
   }

   public static void chip(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, boolean hover, boolean down) {
      chip(g, x, y, w, h, radius, hover);
      if (down) {
         press(g, x, y, w, h, radius);
      }
   }

   public static void chip(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float hover, float strength) {
      plate(g, x, y, w, h, radius, hover, strength);
   }

   public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, boolean hover) {
      toggle(g, x, y, on, hover, null);
   }

   public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, boolean hover, Object key) {
      float t = key == null ? (on ? 1.0F : 0.0F) : anim(key, on, 180);
      int edge = mix(hover ? SWITCH_OFF_EDGE_HOVER : SWITCH_OFF_EDGE, GREEN, t);
      flat(g, x, y, 46, 26, 6, mix(SWITCH_OFF, 0xE83C8A30, t), edge);
      rect(g, x + 4 + Math.round(20 * t), y + 4, 18, 18, mix(MUTED, TEXT, t));
   }

   public static float anim(Object key, boolean on, int ms) {
      long now = nowNanos();
      float target = on ? 1.0F : 0.0F;
      Fx.Anim a = ANIMS.get(key);
      if (a == null) {
         if (ANIMS.size() > 4000) {
            forgetFinished();
         }

         a = new Fx.Anim();
         a.from = a.to = target;
         ANIMS.put(key, a);
      } else if (a.to != target) {
         float current = value(a, now);
         a.from = current;
         a.to = target;
         a.start = now;
         a.length = Math.max(60L, Math.round((double)ms * Math.abs(target - current))) * 1000000L;
      }

      return value(a, now);
   }

   private static void forgetFinished() {
      ANIMS.values().removeIf(done -> done.length <= 0L);
      if (ANIMS.size() > 4000) {
         ANIMS.clear();
      }
   }

   static void forget(Predicate<Object> which) {
      ANIMS.keySet().removeIf(which);
   }

   private static float value(Fx.Anim a, long now) {
      if (a.length <= 0L) {
         return a.to;
      }

      float t = (float)(now - a.start) / (float)a.length;
      if (t >= 1.0F) {
         a.length = 0L;
         return a.to;
      }

      if (t <= 0.0F) {
         return a.from;
      }

      float left = 1.0F - t;
      return a.from + (a.to - a.from) * (1.0F - left * left * left);
   }

   public static float bezier(float x1, float y1, float x2, float y2, float x) {
      if (x <= 0.0F) {
         return 0.0F;
      }

      if (x >= 1.0F) {
         return 1.0F;
      }

      float lo = 0.0F;
      float hi = 1.0F;
      float t = x;

      for (int i = 0; i < 24; i++) {
         float u = 1.0F - t;
         float cx = 3.0F * u * u * t * x1 + 3.0F * u * t * t * x2 + t * t * t;
         if (cx < x) {
            lo = t;
         } else {
            hi = t;
         }

         t = (lo + hi) / 2.0F;
      }

      float u = 1.0F - t;
      return 3.0F * u * u * t * y1 + 3.0F * u * t * t * y2 + t * t * t;
   }

   public static void slider(GuiGraphicsExtractor g, int x, int cy, int w, float t) {
      slider(g, x, cy, w, t, 0.0F);
   }

   public static void slider(GuiGraphicsExtractor g, int x, int cy, int w, float t, float hover) {
      if (w > 0) {
         t = Math.max(0.0F, Math.min(1.0F, t));
         hover = Math.max(0.0F, Math.min(1.0F, hover));
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(cy - 3);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(2, d.y(cy + 3) - y0);
         int r = Math.round(3.0F * d.s);
         int hair = d.hair();
         int kw = Math.max(1, Math.min(pw, Math.round(18.0F * d.s)));
         int kh = Math.max(ph, Math.round(13.0F * d.s));
         if ((kh - ph & 1) != 0) {
            kh++;
         }

         int kx = x0 + Math.round((pw - kw) * t);
         int ky = y0 + (ph - kh) / 2;
         int filled = Math.round(pw * t);
         d.enter(g);
         pixelRound(g, x0, y0, pw, ph, r, SLIDER_TRACK);
         if (filled > 0) {
            pixelRound(g, x0, y0, Math.max(Math.min(pw, ph), filled), ph, r, SLIDER_FILL);
         }

         if (hover < 1.0F) {
            pixelRing(g, x0, y0, pw, ph, r, hair, fade(SLIDER_EDGE, 1.0F - hover));
         }

         if (hover > 0.0F) {
            pixelRing(g, x0, y0, pw, ph, r, hair, fade(872415231, hover));
         }

         pixelRound(g, kx, ky, kw, kh, Math.min(kw, kh) / 2, -2301721);
         d.leave(g);
      }
   }

   public static float sliderValue(int mx, int x, int w) {
      float v = w > 18 ? (mx - x - 9.0F) / (w - 18.0F) : (w > 0 ? (float)(mx - x) / w : 0.0F);
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   public static void image(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         Identifier picked = iconCopy(texture, Math.max(pw, ph));
         d.enter(g);
         g.blit(RenderPipelines.GUI_TEXTURED, picked, x0, y0, 0.0F, 0.0F, pw, ph, pw, ph, color);
         d.leave(g);
      }
   }

   static Identifier imagePicture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h) {
      int[] box = pixels(g, x, y, w, h);
      int pw = Math.max(1, box[2]);
      int ph = Math.max(1, box[3]);
      return iconCopy(texture, Math.max(pw, ph));
   }

   static void iconPictures(GuiGraphicsExtractor g, Identifier icon, int units, Collection<Identifier> out) {
      float across = units * (new Fx.Dev(g)).s;
      out.add(iconCopy(icon, Math.max(1, (int)Math.floor(across))));
      out.add(iconCopy(icon, Math.max(1, (int)Math.ceil(across))));
   }

   public static void view(GuiGraphicsExtractor g, Identifier picture, int x, int y, int w, int h, float left, float top, float right, float bottom) {
      if (w > 0 && h > 0 && !(right <= left) && !(bottom <= top)) {
         Fx.Dev d = new Fx.Dev(g);
         int x0 = d.x(x);
         int y0 = d.y(y);
         int pw = Math.max(1, d.x(x + w) - x0);
         int ph = Math.max(1, d.y(y + h) - y0);
         int steps = 8192;
         float u = left * 8192.0F;
         int across = Math.max(1, Math.round((right - left) * 8192.0F));
         float v = (1.0F - top) * 8192.0F;
         int down = -Math.max(1, Math.round((bottom - top) * 8192.0F));
         int shade = HudStack.faded(-16777216) >>> 24;
         int color = 0xFF000000 | shade << 16 | shade << 8 | shade;
         d.enter(g);
         g.blit(LiveViewPipeline.OPAQUE, picture, x0, y0, u, v, pw, ph, across, down, 8192, 8192, color);
         d.leave(g);
      }
   }

   private static int[] middle(Fx.Dev d, int x, int y, int w, int h, int screenW, int screenH) {
      int x0 = d.x(x);
      int y0 = d.y(y);
      int boxW = Math.max(1, d.x(x + w) - x0);
      int boxH = Math.max(1, d.y(y + h) - y0);
      int pw = Math.min(boxW, screenW);
      int ph = Math.min(boxH, screenH);
      return new int[]{x0 + (boxW - pw) / 2, y0 + (boxH - ph) / 2, pw, ph, (screenW - pw) / 2, (screenH - ph) / 2};
   }

   public static void viewMiddle(GuiGraphicsExtractor g, Identifier picture, int x, int y, int w, int h, int pictureW, int pictureH) {
      if (w > 0 && h > 0 && pictureW > 0 && pictureH > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int[] m = middle(d, x, y, w, h, pictureW, pictureH);
         int shade = HudStack.faded(-16777216) >>> 24;
         int color = 0xFF000000 | shade << 16 | shade << 8 | shade;
         d.enter(g);
         g.blit(LiveViewPipeline.OPAQUE, picture, m[0], m[1], m[4], pictureH - m[5], m[2], m[3], m[2], -m[3], pictureW, pictureH, color);
         d.leave(g);
      }
   }

   public static void overMiddle(GuiGraphicsExtractor g, int x, int y, int w, int h, int screenW, int screenH, Runnable draw) {
      if (w > 0 && h > 0 && screenW > 0 && screenH > 0) {
         Fx.Dev d = new Fx.Dev(g);
         int[] m = middle(d, x, y, w, h, screenW, screenH);
         d.enter(g);

         try {
            g.pose().translate(m[0] - m[4], m[1] - m[5]);
            g.pose().scale(d.gui, d.gui);
            draw.run();
         } finally {
            d.leave(g);
         }
      }
   }

   private static Identifier iconCopy(Identifier texture, int pixels) {
      String path = texture.getPath();
      if (path.startsWith("textures/gui/icons/") && path.endsWith(".png")) {
         boolean small = path.endsWith("_1x.png");
         return small == pixels <= 60
            ? texture
            : ICON_PAIRS.computeIfAbsent(
               texture,
               key -> Identifier.fromNamespaceAndPath(
                  key.getNamespace(), small ? path.substring(0, path.length() - 7) + ".png" : path.substring(0, path.length() - 4) + "_1x.png"
               )
            );
      } else {
         return texture;
      }
   }

   public static void wordmark(GuiGraphicsExtractor g, float centerX, float midY, float px) {
      textCentered(g, "Cubeon Client", centerX, midY, px, true, TEXT);
   }

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   private static Fx.GameFace[] gameFaces(boolean bold) {
      List<Fx.GameFace> faces = new ArrayList<>();
      if (bold) {
         faces.add(gameFace("fx-gui-s", 9, 1));
      }

      for (int perUnit = 1; perUnit <= 4; perUnit++) {
         faces.add(gameFace(bold ? "fx-legacy-b" : "fx-gui-s", bold ? 11 : 9, perUnit));
         faces.add(gameFace(bold ? "fx-legacy-t" : "fx-legacy-s", bold ? 14 : 11, perUnit));
      }

      faces.sort(Comparator.comparingInt(Fx.GameFace::pixels));
      return faces.toArray(new Fx.GameFace[0]);
   }

   private static Fx.GameFace gameFace(String family, int units, int perUnit) {
      return new Fx.GameFace(units, perUnit, new Resource(Identifier.fromNamespaceAndPath("cubeon-client", family + "-g" + perUnit)));
   }

   private static Fx.GameFace gameFace(boolean bold, int size) {
      Fx.GameFace[] faces = bold ? GAME_BOLD : GAME_SEMIBOLD;
      Fx.GameFace pick = faces[0];

      for (Fx.GameFace face : faces) {
         if (face.pixels() <= size) {
            pick = face;
         }
      }

      return pick;
   }

   private static int gameSize(Fx.GameFace face, int size) {
      return Math.max(size, face.pixels());
   }

   private static Component gameText(String text, Resource font) {
      return Component.literal(text).withStyle(Style.EMPTY.withFont(font));
   }

   private static float gameW(String text, char kind, int size) {
      if (kind == 'i') {
         return font().width(gameText(text, GAME_ICONS)) * (size / 11.0F);
      }

      Fx.GameFace face = gameFace(kind == 'b', size);
      return font().width(gameText(text, face.font())) * ((float)gameSize(face, size) / face.units());
   }

   private static void game(GuiGraphicsExtractor g, String text, char kind, int size, float startX, float baseline, int color) {
      Resource font = GAME_ICONS;
      float k = size / 11.0F;
      float base = baseline;
      if (kind != 'i') {
         Fx.GameFace face = gameFace(kind == 'b', size);
         int drawn = gameSize(face, size);
         font = face.font();
         k = (float)drawn / face.units();
         base = baseline + Math.round(0.3635F * (drawn - size));
      }

      g.pose().pushMatrix();
      g.pose().translate(Math.round(startX), base - 7.0F * k);
      g.pose().scale(k, k);
      g.text(font(), gameText(text, font), 0, 0, color, false);
      g.pose().popMatrix();
   }

   private static int textSize(float px, float scale) {
      return Math.max(6, Math.min(200, (int)Math.floor(px * scale + 0.01F)));
   }

   private static int iconSize(float px, float scale) {
      int size = Math.max(12, Math.min(200, Math.round(px * scale)));
      return size - (size & 1);
   }

   public static int textW(String text, float px, boolean bold) {
      return measure(text, px, bold, 0.0F, false);
   }

   public static int textWTabular(String text, float px, boolean bold) {
      return measure(text, px, bold, 0.0F, true);
   }

   public static int textCapsW(String text, float px, boolean bold) {
      return measure(text, px, bold, 0.06F, false);
   }

   private static int measure(String text, float px, boolean bold, float tracking, boolean tabular) {
      if (text != null && !text.isEmpty()) {
         int size = textSize(px, lastScale);
         float own = FxText.width(text, bold, size, tracking, tabular);
         if (Float.isNaN(own)) {
            if (!FxText.ready()) {
               return (int)Math.ceil(gameW(text, (char)(bold ? 98 : 115), size) / lastScale);
            }

            own = mixed(null, text, bold, size, 0.0F, 0, 0);
         }

         return (int)Math.ceil(own / lastScale);
      } else {
         return 0;
      }
   }

   public static void text(GuiGraphicsExtractor g, String text, float x, float midY, float px, boolean bold, int color) {
      line(g, text, 0, x, midY, px, bold, color, 0.0F, false);
   }

   public static void textCentered(GuiGraphicsExtractor g, String text, float centerX, float midY, float px, boolean bold, int color) {
      line(g, text, 1, centerX, midY, px, bold, color, 0.0F, false);
   }

   public static void textRight(GuiGraphicsExtractor g, String text, float rightX, float midY, float px, boolean bold, int color) {
      line(g, text, 2, rightX, midY, px, bold, color, 0.0F, false);
   }

   public static void textTabular(GuiGraphicsExtractor g, String text, float x, float midY, float px, boolean bold, int color) {
      line(g, text, 0, x, midY, px, bold, color, 0.0F, true);
   }

   public static void textCenteredTabular(GuiGraphicsExtractor g, String text, float centerX, float midY, float px, boolean bold, int color) {
      line(g, text, 1, centerX, midY, px, bold, color, 0.0F, true);
   }

   public static void textRightTabular(GuiGraphicsExtractor g, String text, float rightX, float midY, float px, boolean bold, int color) {
      line(g, text, 2, rightX, midY, px, bold, color, 0.0F, true);
   }

   public static void textCaps(GuiGraphicsExtractor g, String text, float x, float midY, float px, boolean bold, int color) {
      line(g, text, 0, x, midY, px, bold, color, 0.06F, false);
   }

   public static void textCapsCentered(GuiGraphicsExtractor g, String text, float centerX, float midY, float px, boolean bold, int color) {
      line(g, text, 1, centerX, midY, px, bold, color, 0.06F, false);
   }

   public static void textCapsRight(GuiGraphicsExtractor g, String text, float rightX, float midY, float px, boolean bold, int color) {
      line(g, text, 2, rightX, midY, px, bold, color, 0.06F, false);
   }

   public static void textTracked(GuiGraphicsExtractor g, String text, float x, float midY, float px, boolean bold, int color, float tracking) {
      line(g, text, 0, x, midY, px, bold, color, tracking, false);
   }

   private static void line(
      GuiGraphicsExtractor g, String text, int align, float x, float midY, float px, boolean bold, int color, float tracking, boolean tabular
   ) {
      if (text != null && !text.isEmpty()) {
         Fx.Dev d = new Fx.Dev(g);
         int size = textSize(px, d.s);
         int baseline = Math.round(d.ty + midY * d.s - 7.0F + 0.3635F * size) + Math.round(7.0F);
         float anchor = d.tx + x * d.s;
         float own = FxText.width(text, bold, size, tracking, tabular);
         d.enter(g);
         if (!Float.isNaN(own)) {
            float start = align == 0 ? Math.round(anchor) : (align == 1 ? anchor - own / 2.0F : Math.round(anchor) - own);
            if (FxText.draw(g, text, bold, size, start, baseline, color, tracking, tabular)) {
               d.leave(g);
               return;
            }
         }

         if (FxText.ready()) {
            float width = mixed(null, text, bold, size, 0.0F, 0, 0);
            float start = align == 0 ? Math.round(anchor) : (align == 1 ? Math.round(anchor - width / 2.0F) : Math.round(anchor - width));
            mixed(g, text, bold, size, start, baseline, color);
         } else {
            char kind = (char)(bold ? 98 : 115);
            float width = gameW(text, kind, size);
            float start = align == 0 ? Math.round(anchor) : (align == 1 ? Math.round(anchor - width / 2.0F) : Math.round(anchor - width));
            game(g, text, kind, size, start, baseline, color);
         }

         d.leave(g);
      }
   }

   private static float mixed(GuiGraphicsExtractor g, String text, boolean bold, int size, float startX, int baseline, int color) {
      float pen = startX;
      float k = size * 0.104F;
      int n = text.length();
      int i = 0;

      while (i < n) {
         int code = text.codePointAt(i);
         boolean own = FxText.covers(code, bold);
         int j = i + Character.charCount(code);

         while (j < n) {
            int next = text.codePointAt(j);
            if (FxText.covers(next, bold) != own) {
               break;
            }

            j += Character.charCount(next);
         }

         String run = text.substring(i, j);
         i = j;
         if (own) {
            float width = FxText.width(run, bold, size);
            if (!Float.isNaN(width)) {
               if (g != null) {
                  FxText.draw(g, run, bold, size, pen, baseline, color);
               }

               pen += width;
            }
         } else {
            if (g != null) {
               g.pose().pushMatrix();
               g.pose().translate(Math.round(pen), baseline - 7.0F * k);
               g.pose().scale(k, k);
               g.text(font(), run, 0, 0, color, false);
               g.pose().popMatrix();
            }

            pen += font().width(run) * k;
         }
      }

      return pen - startX;
   }

   private static String dots(boolean bold) {
      return FxText.covers(8230, bold) ? "…" : "...";
   }

   public static String fit(String text, int maxWidth, float px, boolean bold) {
      if (text == null) {
         return "";
      } else {
         return textW(text, px, bold) <= maxWidth ? text : shortened(text, maxWidth, px, bold);
      }
   }

   private static String shortened(String text, int maxWidth, float px, boolean bold) {
      String dots = dots(bold);
      String out = text.stripTrailing();

      while (out.length() > 1 && textW(out + dots, px, bold) > maxWidth) {
         int cut = out.length() - 1;
         if (cut > 0 && Character.isLowSurrogate(out.charAt(cut)) && Character.isHighSurrogate(out.charAt(cut - 1))) {
            cut--;
         }

         out = out.substring(0, cut).stripTrailing();
      }

      return out + dots;
   }

   public static List<String> wrap(String text, int maxWidth, float px, boolean bold, int maxLines) {
      List<String> lines = new ArrayList<>();
      if (text != null && !text.isEmpty()) {
         StringBuilder line = new StringBuilder();

         for (String part : text.split(" ")) {
            String word = part;

            while (word.length() > 1 && textW(word, px, bold) > maxWidth) {
               if (line.length() > 0) {
                  lines.add(line.toString());
                  line = new StringBuilder();
               }

               int cut = breakAt(word, maxWidth, px, bold);
               lines.add(word.substring(0, cut));
               word = word.substring(cut);
            }

            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && textW(candidate, px, bold) > maxWidth) {
               lines.add(line.toString());
               line = new StringBuilder(word);
            } else {
               line = new StringBuilder(candidate);
            }
         }

         if (line.length() > 0) {
            lines.add(line.toString());
         }

         if (maxLines > 0 && lines.size() > maxLines) {
            List<String> cut = new ArrayList<>(lines.subList(0, maxLines));
            cut.set(maxLines - 1, shortened(cut.get(maxLines - 1), maxWidth, px, bold));
            return cut;
         } else {
            return lines;
         }
      } else {
         return lines;
      }
   }

   private static int breakAt(String word, int maxWidth, float px, boolean bold) {
      int cut = Character.charCount(word.codePointAt(0));

      while (cut < word.length()) {
         int next = cut + Character.charCount(word.codePointAt(cut));
         if (textW(word.substring(0, next), px, bold) > maxWidth) {
            break;
         }

         cut = next;
      }

      return cut;
   }

   private static boolean ownFont(String text, boolean bold) {
      if (!FxText.ready()) {
         return false;
      }

      int i = 0;

      while (i < text.length()) {
         int code = text.codePointAt(i);
         i += Character.charCount(code);
         if (!FxText.covers(code, bold)) {
            return false;
         }
      }

      return true;
   }

   public static void icon(GuiGraphicsExtractor g, String symbol, float centerX, float centerY, float px, int color) {
      if (symbol != null && !symbol.isEmpty()) {
         Fx.Dev d = new Fx.Dev(g);
         int size = iconSize(px, d.s);
         float own = FxText.iconWidth(symbol, size);
         d.enter(g);
         if (Float.isNaN(own)
            || !FxText.icon(
               g,
               symbol,
               size,
               Math.round(d.tx + centerX * d.s - own / 2.0F),
               Math.round(d.ty + centerY * d.s - 7.0F + 0.4875F * size) + Math.round(7.0F),
               color
            )) {
            game(g, symbol, 'i', size, d.tx + centerX * d.s - gameW(symbol, 'i', size) / 2.0F, Math.round(d.ty + centerY * d.s + 0.4875F * size), color);
         }

         d.leave(g);
      }
   }

   public static void icon(GuiGraphicsExtractor g, String symbol, float centerX, float centerY, float px, int color, float degrees, float scale) {
      if (Math.abs(degrees) < 0.01F && Math.abs(scale - 1.0F) < 0.001F) {
         icon(g, symbol, centerX, centerY, px, color);
      } else if (symbol != null && !symbol.isEmpty()) {
         Fx.Dev d = new Fx.Dev(g);
         int size = iconSize(px, d.s);
         float own = FxText.iconWidth(symbol, size);
         d.enter(g);
         g.pose().translate(d.tx + centerX * d.s, d.ty + centerY * d.s);
         g.pose().rotate((float)Math.toRadians(degrees));
         g.pose().scale(scale, scale);
         if (Float.isNaN(own) || !FxText.icon(g, symbol, size, Math.round(-own / 2.0F), Math.round(0.4875F * size), color)) {
            game(g, symbol, 'i', size, -gameW(symbol, 'i', size) / 2.0F, Math.round(0.4875F * size), color);
         }

         d.leave(g);
      }
   }

   public static void pixelText(GuiGraphicsExtractor g, String text, float x, float y, float scale, int color) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      g.text(font(), text, 0, 0, color, true);
      g.pose().popMatrix();
   }

   public static int alpha(int color, int alpha) {
      return color & 16777215 | (Math.max(0, Math.min(255, alpha)) & 0xFF) << 24;
   }

   public static int fade(int color, float amount) {
      int a = Math.round((color >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, amount)));
      return color & 16777215 | a << 24;
   }

   public static int mix(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int aa = a >>> 24 & 0xFF;
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >>> 24 & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return Math.round(aa + (ba - aa) * t) << 24 | Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
   }

   public static int lighten(int color, float amount) {
      return mix(color, alpha(-1, color >>> 24 & 0xFF), amount);
   }

   static {
      for (int r = 1; r <= 160; r++) {
         CIRCLES[r] = tex("c" + r);
         RINGS[1][r] = tex("g" + r + "_1");
         RINGS[2][r] = tex("g" + r + "_2");
         TOPS[r] = tex("top" + r);
      }

      frameLength = 16666667L;
      popScale = 1.0F;
      FACES = new ConcurrentHashMap<>();
      ANIMS = new HashMap<>();
      ICON_PAIRS = new HashMap<>();

   }

   private static final class Anim {
      float from;
      float to;
      long start;
      long length;
   }

   public static final class Canvas {
      public final float scale;
      public final int w;
      public final int h;
      public final int mx;
      public final int my;

      Canvas(float scale, int w, int h, int mx, int my) {
         this.scale = scale;
         this.w = w;
         this.h = h;
         this.mx = mx;
         this.my = my;
      }
   }

   private static final class Dev {
      final float s;
      final float tx;
      final float ty;
      final float gui = Minecraft.getInstance().getWindow().getGuiScale();

      Dev(GuiGraphicsExtractor g) {
         this.s = Math.max(0.01F, g.pose().m00() * this.gui);
         this.tx = g.pose().m20() * this.gui;
         this.ty = g.pose().m21() * this.gui;
         Fx.lastScale = this.s;
      }

      int x(float v) {
         return Math.round(this.tx + v * this.s);
      }

      int y(float v) {
         return Math.round(this.ty + v * this.s);
      }

      int len(float v) {
         return Math.max(v > 0.0F ? 1 : 0, Math.round(v * this.s));
      }

      int hair() {
         return Math.max(1, Math.round(this.s * 0.85F));
      }

      void enter(GuiGraphicsExtractor g) {
         g.pose().pushMatrix();
         Fx.pixelSpace(g);
      }

      void leave(GuiGraphicsExtractor g) {
         g.pose().popMatrix();
      }
   }

   private record GameFace(int units, int perUnit, Resource font) {
      int pixels() {
         return this.units * this.perUnit;
      }
   }

   public static final class Icons {
      public static final String GLOBE = "\ue80b";
      public static final String CART = "\ue8cc";
      public static final String ARROW_OUTWARD = "\uf8ce";
      public static final String ADD = "\ue145";
      public static final String APPS = "\ue5c3";
      public static final String BACK = "\ue5c4";
      public static final String CHART = "\ue26b";
      public static final String CHAT = "\ue8af";
      public static final String CHECKROOM = "\uf19e";
      public static final String CHEVRON_LEFT = "\ue5cb";
      public static final String CHEVRON_RIGHT = "\ue5cc";
      public static final String CLOSE = "\ue5cd";
      public static final String CAMERA = "\ue412";
      public static final String DELETE = "\ue92e";
      public static final String DIAMOND = "\uead5";
      public static final String EYE = "\ue8f4";
      public static final String FOLDER = "\ue2c8";
      public static final String GAMEPAD = "\uea28";
      public static final String GRID = "\ue9b0";
      public static final String GROUP = "\uea21";
      public static final String LAN = "\ueb2f";
      public static final String LAYERS = "\ue53b";
      public static final String LOGOUT = "\ue9ba";
      public static final String PERSON = "\uf0d3";
      public static final String REPORT = "\uf052";
      public static final String SEARCH = "\uef7a";
      public static final String SETTINGS = "\ue8b8";
      public static final String STORE = "\uea12";
      public static final String TROPHY = "\uea23";
      public static final String UNDO = "\ue042";
      public static final String TUNE = "\ue429";
      public static final String UNDO_ARROW = "\ue166";
      public static final String REDO = "\ue15a";
      public static final String RESET = "\uf053";
      public static final String CHECK = "\ue5ca";
      public static final String BLOCK = "\ue14b";
      public static final String POWER = "\ue8ac";
      public static final String CROWN = "\uecb3";
      public static final String MASK = "\uf5e4";
      public static final String GLOVE = "\uea2c";
      public static final String FOOTPRINT = "\uf87d";
      public static final String BACKPACK = "\uf19c";
      public static final String SHIELD = "\ue75b";
      public static final String BIRD = "\uf555";
      public static final String BANNER = "\ue866";
      public static final String SPARKLES = "\ue65f";
      public static final String PAW = "\ue91d";
      public static final String WAVE = "\uea1d";
      public static final String EDIT = "\ue150";
      public static final String TURN = "\ue577";

      private Icons() {
      }
   }

   public static final class Kept {
      private String text;
      private int room;
      private float px;
      private boolean bold;
      private int lines;
      private boolean wrapping;
      private float scale;
      private String fitted;
      private List<String> wrapped;

      public String fit(String text, int maxWidth, float px, boolean bold) {
         if (this.same(text, maxWidth, px, bold, false, 0)) {
            return this.fitted;
         }

         this.fitted = Fx.fit(text, maxWidth, px, bold);
         this.keep(text, maxWidth, px, bold, false, 0);
         return this.fitted;
      }

      public List<String> wrap(String text, int maxWidth, float px, boolean bold, int maxLines) {
         if (this.same(text, maxWidth, px, bold, true, maxLines)) {
            return this.wrapped;
         }

         this.wrapped = Fx.wrap(text, maxWidth, px, bold, maxLines);
         this.keep(text, maxWidth, px, bold, true, maxLines);
         return this.wrapped;
      }

      private boolean same(String text, int maxWidth, float px, boolean bold, boolean wrapping, int lines) {
         return this.text != null
            && this.text.equals(text)
            && this.room == maxWidth
            && this.px == px
            && this.bold == bold
            && this.wrapping == wrapping
            && this.lines == lines
            && this.scale == Fx.lastScale
            && FxText.ready();
      }

      private void keep(String text, int maxWidth, float px, boolean bold, boolean wrapping, int lines) {
         this.text = text != null && Fx.ownFont(text, bold) ? text : null;
         this.room = maxWidth;
         this.px = px;
         this.bold = bold;
         this.wrapping = wrapping;
         this.lines = lines;
         this.scale = Fx.lastScale;
      }
   }
}
