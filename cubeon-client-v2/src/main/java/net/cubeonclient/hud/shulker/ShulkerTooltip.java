package net.cubeonclient.hud.shulker;

import java.util.ArrayList;
import java.util.List;
import net.cubeonclient.hud.modules.impl.utility.ShulkerPreviewModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import org.joml.Vector2ic;

public final class ShulkerTooltip {
   private static final int SLOT = 18;
   private static final int COLUMNS = 9;
   private static final int ROWS = 3;
   private static final int GRID_X = 7;
   private static final int GRID_Y = 17;
   private static final int SKIRT = 7;
   public static final int WIDTH = 176;
   public static final int HEIGHT = 78;
   private static final int EDGE = -16777216;
   private static final int LIT = -1;
   private static final int SHADE = -11184811;
   private static final int FACE = -3750202;
   private static final int WELL = -7631989;
   private static final int WELL_SHADE = -13158601;
   private static final int TITLE = -12566464;
   private static final int DEFAULT_BOX = -7180661;
   private static final int NO_TINT = 0;
   private static final Identifier SELECTED = Identifier.withDefaultNamespace("textures/gui/sprites/hud/hotbar_selection.png");
   private static final int SELECT_W = 24;
   private static final int SELECT_H = 23;
   private static final int RING_INSET = 4;

   private ShulkerTooltip() {
   }

   private record Beside(int px, int py) implements ClientTooltipPositioner {
      private static final int FRAME = 4;
      private static final int GAP = 1;

      public Vector2ic positionTooltip(int screenWidth, int screenHeight, int x, int y, int width, int height) {
         int w = width + 8;
         int h = height + 8;
         int below = this.py + 78 + 1;
         if (below + h <= screenHeight) {
            return text(fit(this.px, w, screenWidth), below);
         }

         int above = this.py - 1 - h;
         if (above >= 0) {
            return text(fit(this.px, w, screenWidth), above);
         }

         int right = this.px + 176 + 1;
         int left = this.px - 1 - w;
         int beside = right + w <= screenWidth ? right : (left >= 0 ? left : fit(this.px, w, screenWidth));
         return text(beside, fit(this.py, h, screenHeight));
      }

      private static Vector2ic text(int x, int y) {
         return new Vector2i(x + 4, y + 4);
      }

      private static int fit(int at, int size, int limit) {
         return Math.max(0, Math.min(at, limit - size));
      }
   }

   public static final class Component implements ClientTooltipComponent {
      private final net.minecraft.network.chat.Component title;
      private final List<ItemStack> items;
      private final DyeColor colour;
      private final ItemStack source;
      private static ShulkerTooltip.Palette palette;
      private static int paletteTint;
      private static ItemStack readStack;
      private static boolean readAdvanced;
      private static List<ClientTooltipComponent> readLines;

      public Component(ShulkerData data) {
         this.title = data.title();
         this.items = data.items();
         this.colour = data.colour();
         this.source = data.source();
      }

      public int getWidth(Font font) {
         return 176;
      }

      public int getHeight(Font font) {
         return 78;
      }

      public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor ctx) {
         this.drawAt(ctx, font, x, y);
      }

      public void drawWhole(GuiGraphicsExtractor ctx, Font font, int mouseX, int mouseY, ClientTooltipPositioner positioner) {
         Vector2ic at = positioner.positionTooltip(ctx.guiWidth(), ctx.guiHeight(), mouseX, mouseY, 176, 78);
         this.drawAt(ctx, font, at.x(), at.y());
      }

      private void drawAt(GuiGraphicsExtractor ctx, Font font, int x, int y) {
         ShulkerFocus.drawing(this.source, this.items);
         int focused = ShulkerFocus.slot();
         int tint = 0;
         if (ShulkerPreviewModule.matchesColour()) {
            tint = this.colour != null ? 0xFF000000 | this.colour.getTextureDiffuseColor() : -7180661;
         }

         ShulkerTooltip.Palette colours = palette;
         if (colours == null || paletteTint != tint) {
            colours = new ShulkerTooltip.Palette(tint);
            palette = colours;
            paletteTint = tint;
         }

         ctx.pose().pushMatrix();

         try {
            panel(ctx, x, y, colours);
            ctx.text(font, this.title, x + 8, y + 6, -12566464, false);

            for (int slot = 0; slot < 27; slot++) {
               well(ctx, itemX(x, slot) - 1, itemY(y, slot) - 1, colours);
            }

            for (int slot = 0; slot < 27 && slot < this.items.size(); slot++) {
               ItemStack stack = this.items.get(slot);
               if (!stack.isEmpty()) {
                  ctx.item(stack, itemX(x, slot), itemY(y, slot));
                  ctx.itemDecorations(font, stack, itemX(x, slot), itemY(y, slot));
               }
            }

            if (focused >= 0 && focused < 27) {
               ctx.nextStratum();
               ctx.blit(RenderPipelines.GUI_TEXTURED, ShulkerTooltip.SELECTED, itemX(x, focused) - 4, itemY(y, focused) - 4, 0.0F, 0.0F, 24, 23, 24, 23);
            }
         } finally {
            ctx.pose().popMatrix();
         }

         if (focused >= 0 && focused < this.items.size()) {
            reading(ctx, font, this.items.get(focused), x, y);
         }
      }

      private static int itemX(int x, int slot) {
         return x + 7 + slot % 9 * 18 + 1;
      }

      private static int itemY(int y, int slot) {
         return y + 17 + slot / 9 * 18 + 1;
      }

      private static void reading(GuiGraphicsExtractor ctx, Font font, ItemStack stack, int x, int y) {
         Minecraft client = Minecraft.getInstance();
         boolean advanced = client.options.advancedItemTooltips;
         List<ClientTooltipComponent> lines = readLines;
         if (lines == null || readAdvanced != advanced || readStack != stack && !ItemStack.matches(readStack, stack)) {
            List<ClientTooltipComponent> built = new ArrayList<>();

            for (net.minecraft.network.chat.Component line : Screen.getTooltipFromItem(client, stack)) {
               built.add(ClientTooltipComponent.create(line.getVisualOrderText()));
            }

            lines = built;
            readLines = lines;
            readStack = stack;
            readAdvanced = advanced;
         }

         if (!lines.isEmpty()) {
            ctx.tooltip(font, lines, 0, 0, new ShulkerTooltip.Beside(x, y), null, false);
         }
      }

      private static void panel(GuiGraphicsExtractor ctx, int x, int y, ShulkerTooltip.Palette p) {
         int w = 176;
         int h = 78;
         span(ctx, x, y, 2, w - 4, -16777216);
         px(ctx, x + 1, y + 1, -16777216);
         span(ctx, x, y + 1, 2, w - 4, p.lit);
         px(ctx, x + w - 3, y + 1, -16777216);
         px(ctx, x, y + 2, -16777216);
         span(ctx, x, y + 2, 1, w - 4, p.lit);
         px(ctx, x + w - 3, y + 2, p.face);
         px(ctx, x + w - 2, y + 2, -16777216);
         px(ctx, x, y + 3, -16777216);
         span(ctx, x, y + 3, 1, 3, p.lit);
         span(ctx, x, y + 3, 4, w - 4, p.face);
         span(ctx, x, y + 3, w - 3, w - 2, p.shade);
         px(ctx, x + w - 1, y + 3, -16777216);
         ctx.fill(x, y + 4, x + 1, y + h - 4, -16777216);
         ctx.fill(x + 1, y + 4, x + 3, y + h - 4, p.lit);
         ctx.fill(x + 3, y + 4, x + w - 3, y + h - 4, p.face);
         ctx.fill(x + w - 3, y + 4, x + w - 1, y + h - 4, p.shade);
         ctx.fill(x + w - 1, y + 4, x + w, y + h - 4, -16777216);
         px(ctx, x, y + h - 4, -16777216);
         span(ctx, x, y + h - 4, 1, 2, p.lit);
         span(ctx, x, y + h - 4, 3, w - 5, p.face);
         span(ctx, x, y + h - 4, w - 4, w - 2, p.shade);
         px(ctx, x + w - 1, y + h - 4, -16777216);
         px(ctx, x + 1, y + h - 3, -16777216);
         px(ctx, x + 2, y + h - 3, p.face);
         span(ctx, x, y + h - 3, 3, w - 2, p.shade);
         px(ctx, x + w - 1, y + h - 3, -16777216);
         px(ctx, x + 2, y + h - 2, -16777216);
         span(ctx, x, y + h - 2, 3, w - 3, p.shade);
         px(ctx, x + w - 2, y + h - 2, -16777216);
         span(ctx, x, y + h - 1, 3, w - 3, -16777216);
      }

      private static void well(GuiGraphicsExtractor ctx, int x, int y, ShulkerTooltip.Palette p) {
         ctx.fill(x, y, x + 18, y + 18, p.lit);
         ctx.fill(x, y, x + 18 - 1, y + 18 - 1, p.wellShade);
         ctx.fill(x + 1, y + 1, x + 18 - 1, y + 18 - 1, p.well);
      }

      private static void span(GuiGraphicsExtractor ctx, int x, int y, int from, int to, int colour) {
         ctx.fill(x + from, y, x + to + 1, y + 1, colour);
      }

      private static void px(GuiGraphicsExtractor ctx, int x, int y, int colour) {
         ctx.fill(x, y, x + 1, y + 1, colour);
      }
   }

   private static final class Palette {
      final int lit;
      final int shade;
      final int face;
      final int well;
      final int wellShade;

      Palette(int rgb) {
         if (rgb == 0) {
            this.lit = -1;
            this.shade = -11184811;
            this.face = -3750202;
            this.well = -7631989;
            this.wellShade = -13158601;
         } else {
            this.lit = tint(-1, rgb);
            this.shade = tint(-11184811, rgb);
            this.face = tint(-3750202, rgb);
            this.well = tint(-7631989, rgb);
            this.wellShade = tint(-13158601, rgb);
         }
      }

      private static int tint(int grey, int dye) {
         return 0xFF000000 | channel(grey >> 16, dye >> 16) << 16 | channel(grey >> 8, dye >> 8) << 8 | channel(grey, dye);
      }

      private static int channel(int grey, int dye) {
         int g = grey & 0xFF;
         int d = dye & 0xFF;
         float light = d + (255 - d) * 0.35F;
         return Math.round(g * light / 255.0F);
      }
   }
}
