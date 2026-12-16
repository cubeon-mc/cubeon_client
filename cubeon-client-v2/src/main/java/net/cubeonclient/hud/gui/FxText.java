package net.cubeonclient.hud.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

public final class FxText {
   private static final int PAGE = 512;
   private static final int MIN_CELL = 16;
   private static final int MAX_PAGES = 48;
   private static boolean rowsBroken;
   private static final FxText.Cell BLANK = new FxText.Cell();
   private static final Long2ObjectOpenHashMap<FxText.Cell> CELLS = new Long2ObjectOpenHashMap();
   private static final List<FxText.Page> PAGES = new ArrayList<>();
   private static int current;
   private static boolean broken;
   private static boolean anyDirty;
   private static boolean hooked;
   private static boolean startOver;
   private static final String AHEAD_LETTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .,:-'%/()!?&+";
   private static final int AHEAD_MAX_PAGES = 12;
   private static int[] aheadSizes = new int[0];
   private static boolean[] aheadBold = new boolean[0];
   private static int aheadNext;

   private FxText() {
   }

   static boolean ready() {
      return !broken;
   }

   static boolean covers(int code, boolean bold) {
      if (broken) {
         return false;
      }

      try {
         return !Float.isNaN(FxGlyphs.face(bold).advance(code));
      } catch (Throwable failure) {
         giveUp(failure);
         return false;
      }
   }

   static float width(String text, boolean bold, int size) {
      return width(text, bold, size, 0.0F, false);
   }

   static float width(String text, boolean bold, int size, float tracking, boolean tabular) {
      if (broken) {
         return Float.NaN;
      }

      try {
         return FxGlyphs.width(FxGlyphs.face(bold), text, size, tracking, tabular);
      } catch (Throwable failure) {
         giveUp(failure);
         return Float.NaN;
      }
   }

   static float iconWidth(String symbol, int size) {
      if (broken) {
         return Float.NaN;
      }

      try {
         return FxGlyphs.width(FxGlyphs.icons(), symbol, size, 0.0F, false);
      } catch (Throwable failure) {
         giveUp(failure);
         return Float.NaN;
      }
   }

   static boolean draw(GuiGraphicsExtractor g, String text, boolean bold, int size, float startX, int baseline, int color) {
      return draw(g, text, bold, size, startX, baseline, color, 0.0F, false);
   }

   static boolean draw(GuiGraphicsExtractor g, String text, boolean bold, int size, float startX, int baseline, int color, float tracking, boolean tabular) {
      if (broken) {
         return false;
      }

      try {
         line(g, FxGlyphs.face(bold), text, size, startX, baseline, color, tracking, tabular);
         return true;
      } catch (Throwable failure) {
         giveUp(failure);
         return false;
      }
   }

   static boolean icon(GuiGraphicsExtractor g, String symbol, int size, float startX, int baseline, int color) {
      if (broken) {
         return false;
      }

      try {
         line(g, FxGlyphs.icons(), symbol, size, startX, baseline, color, 0.0F, false);
         return true;
      } catch (Throwable failure) {
         giveUp(failure);
         return false;
      }
   }

   private static void line(
      GuiGraphicsExtractor g, FxGlyphs.Face face, String text, int size, float startX, int baseline, int color, float tracking, boolean tabular
   ) {
      float pen = startX;
      int previous = -1;
      int i = 0;

      while (i < text.length()) {
         int code = text.codePointAt(i);
         i += Character.charCount(code);
         float advance = face.advance(code);
         if (!Float.isNaN(advance)) {
            if (previous != -1 && tracking != 0.0F) {
               pen += tracking * size;
            }

            boolean column = tabular && FxGlyphs.digit(code);
            float at = pen;
            if (column) {
               at += (face.digitCell() - advance) * size / 2.0F;
            } else {
               at = pen += face.spacing(previous, code, tabular) * size;
            }

            int px = (int)Math.floor(at);
            int phase = Math.round((at - px) * 4.0F);
            if (phase == 4) {
               phase = 0;
               px++;
            }

            FxText.Cell cell = cell(face, code, size, phase);
            if (cell != BLANK) {
               g.blit(RenderPipelines.GUI_TEXTURED, cell.page, px + cell.dx, baseline + cell.dy, cell.u, cell.v, cell.w, cell.h, 512, 512, color);
            }

            pen += (column ? face.digitCell() : advance) * size;
            previous = code;
         }
      }

      if (anyDirty && !hooked) {
         upload();
      }
   }

   public static void flush() {
      hooked = true;
      Fx.tick();
      if (anyDirty && !broken) {
         try {
            upload();
         } catch (Throwable failure) {
            giveUp(failure);
         }
      }
   }

   public static void endFrame() {
      if (startOver && !broken) {
         try {
            wipe();
         } catch (Throwable failure) {
            giveUp(failure);
         }
      }
   }

   private static void upload() {
      anyDirty = false;

      for (FxText.Page page : PAGES) {
         if (page.dirty) {
            page.dirty = false;
            int top = page.dirtyTop;
            int bottom = page.dirtyBottom;
            page.dirtyTop = 512;
            page.dirtyBottom = 0;
            if (!uploadRows(page, top, bottom)) {
               page.texture.upload();
            }
         }
      }
   }

   private static boolean uploadRows(FxText.Page page, int top, int bottom) {
      top = Math.max(0, top);
      bottom = Math.min(512, bottom);
      if (!rowsBroken && top < bottom && (top != 0 || bottom != 512)) {
         try {
            GpuTexture texture = page.texture.getTexture();
            if (texture != null && !texture.isClosed()) {
               ByteBuffer rows = page.image.getPixelBytes().slice(top * 512 * 4, (bottom - top) * 512 * 4);
               RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, rows, 0, 0, 0, top, 512, bottom - top);
               return true;
            } else {
               return false;
            }
         } catch (Throwable failure) {
            rowsBroken = true;
            LoggerFactory.getLogger("CubeOnClient").warn("Menu text sends whole letter pages from now on", failure);
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean aheadQueued() {
      return aheadSizes.length > 0;
   }

   static void makeAhead(int[] sizes, boolean[] bold) {
      if (!aheadQueued() && sizes.length != 0 && sizes.length == bold.length) {
         aheadSizes = (int[])sizes.clone();
         aheadBold = (boolean[])bold.clone();
         aheadNext = 0;
      }
   }

   static boolean makeSomeAhead(long budgetNanos) {
      int perSize = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .,:-'%/()!?&+".length() * 4;
      int total = aheadSizes.length * perSize;
      if (!broken && aheadNext < total) {
         if (!startOver && PAGES.size() < 12) {
            long until = System.nanoTime() + budgetNanos;

            try {
               while (aheadNext < total) {
                  int which = aheadNext / perSize;
                  int rest = aheadNext % perSize;
                  aheadNext++;
                  FxGlyphs.Face face = FxGlyphs.face(aheadBold[which]);
                  int code = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .,:-'%/()!?&+".charAt(rest / 4);
                  if (!Float.isNaN(face.advance(code))) {
                     cell(face, code, aheadSizes[which], rest % 4);
                  }

                  if (startOver || PAGES.size() >= 12) {
                     aheadNext = total;
                     break;
                  }

                  if ((aheadNext & 7) == 0 && System.nanoTime() - until >= 0L) {
                     break;
                  }
               }
            } catch (Throwable failure) {
               aheadNext = total;
               LoggerFactory.getLogger("CubeOnClient").debug("Menu letters are not made ahead", failure);
               return false;
            }

            return aheadNext < total;
         } else {
            aheadNext = total;
            return false;
         }
      } else {
         return false;
      }
   }

   private static FxText.Cell cell(FxGlyphs.Face face, int code, int size, int phase) {
      long key = (long)face.index << 60 | (long)size << 40 | (long)phase << 32 | code;
      FxText.Cell cell = (FxText.Cell)CELLS.get(key);
      if (cell != null) {
         return cell;
      }

      FxGlyphs.Bitmap bitmap = face.draw(code, size, phase);
      cell = bitmap == null ? BLANK : store(bitmap);
      if (cell == null) {
         return BLANK;
      }

      CELLS.put(key, cell);
      return cell;
   }

   private static FxText.Cell store(FxGlyphs.Bitmap bitmap) {
      int w = Math.max(16, bitmap.width + 2);
      int h = Math.max(16, bitmap.height + 2);
      if (w <= 512 && h <= 512) {
         if (startOver) {
            return null;
         }

         FxText.Page page = current < PAGES.size() ? PAGES.get(current) : null;
         if (page != null && page.x + w > 512) {
            page.x = 0;
            page.y = page.y + page.rowHeight;
            page.rowHeight = 0;
         }

         if (page == null || page.y + h > 512) {
            page = nextPage();
            if (page == null) {
               return null;
            }
         }

         FxText.Cell cell = new FxText.Cell();
         cell.page = page.id;
         cell.u = page.x;
         cell.v = page.y;
         cell.w = w;
         cell.h = h;
         cell.dx = bitmap.left - 1;
         cell.dy = -bitmap.top - 1;

         for (int y = 0; y < bitmap.height; y++) {
            for (int x = 0; x < bitmap.width; x++) {
               int alpha = bitmap.alpha[y * bitmap.width + x] & 255;
               if (alpha != 0) {
                  page.image.setPixel(page.x + 1 + x, page.y + 1 + y, alpha << 24 | 16777215);
               }
            }
         }

         page.x += w;
         page.rowHeight = Math.max(page.rowHeight, h);
         page.dirty = true;
         page.dirtyTop = Math.min(page.dirtyTop, cell.v);
         page.dirtyBottom = Math.max(page.dirtyBottom, cell.v + h);
         anyDirty = true;
         return cell;
      } else {
         return BLANK;
      }
   }

   private static FxText.Page nextPage() {
      if (!PAGES.isEmpty() && current + 1 < PAGES.size()) {
         current++;
         return PAGES.get(current);
      } else if (PAGES.size() < 48) {
         FxText.Page page = newPage();
         current = PAGES.size() - 1;
         return page;
      } else if (hooked) {
         startOver = true;
         return null;
      } else {
         wipe();
         return PAGES.get(0);
      }
   }

   private static void wipe() {
      startOver = false;
      CELLS.clear();

      for (FxText.Page page : PAGES) {
         page.image.fillRect(0, 0, 512, 512, 0);
         page.x = 0;
         page.y = 0;
         page.rowHeight = 0;
         page.dirty = true;
         page.dirtyTop = 0;
         page.dirtyBottom = 512;
         anyDirty = true;
      }

      current = 0;
   }

   private static FxText.Page newPage() {
      FxText.Page page = new FxText.Page();
      int number = PAGES.size();
      page.id = Identifier.fromNamespaceAndPath("cubeon-client", "dynamic/fx_text_" + number);
      page.image = new NativeImage(Format.RGBA, 512, 512, true);
      page.texture = new DynamicTexture(() -> "CubeOnClient menu text " + number, page.image);
      Minecraft.getInstance().getTextureManager().register(page.id, page.texture);
      PAGES.add(page);
      return page;
   }

   private static void giveUp(Throwable failure) {
      broken = true;
      LoggerFactory.getLogger("CubeOnClient").warn("Menu text falls back to the game's own text drawing", failure);
   }

   private static final class Cell {
      Identifier page;
      int u;
      int v;
      int w;
      int h;
      int dx;
      int dy;
   }

   private static final class Page {
      Identifier id;
      DynamicTexture texture;
      NativeImage image;
      int x;
      int y;
      int rowHeight;
      boolean dirty;
      int dirtyTop = 512;
      int dirtyBottom;
   }
}
