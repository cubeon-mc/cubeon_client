package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.IdentityHashMap;
import net.cubeonclient.hud.mixin.client.FastPulseSheetGlyphAccessor;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;

public final class FastPulseFontPixels {
   public static long captured;
   public static long unsupported;
   public static long errors;
   private static final IdentityHashMap<GpuTextureView, HashMap<FastPulseFontPixels.Region, int[]>> SHEETS = new IdentityHashMap<>();
   private static int pixelCount;
   private static int glyphCount;

   private FastPulseFontPixels() {
   }

   public static void reset() {
      SHEETS.clear();
      pixelCount = 0;
      glyphCount = 0;
   }

   private static Object field(Object owner, String name) throws ReflectiveOperationException {
      Field field = owner.getClass().getDeclaredField(name);
      if (!field.trySetAccessible()) {
         throw new IllegalAccessException(name);
      } else {
         return field.get(owner);
      }
   }

   public static void capture(GlyphBitmap bitmap, BakedSheetGlyph result) {
      if (FastPulseTextBaking.capturesPixels()
         && RenderSystem.isOnRenderThread()
         && result != null
         && bitmap.getClass().getName().equals("net.minecraft.client.gui.font.providers.BitmapProvider$Glyph$1")) {
         try {
            Object glyph = field(bitmap, "this$0");
            NativeImage image = (NativeImage)field(field(glyph, "imageData"), "image");
            int sx = (Integer)field(glyph, "offsetX");
            int sy = (Integer)field(glyph, "offsetY");
            int w = bitmap.getPixelWidth();
            int h = bitmap.getPixelHeight();
            FastPulseSheetGlyphAccessor accessor = (FastPulseSheetGlyphAccessor)result;
            int dx = Math.round(accessor.cubeonclient$u0() * accessor.cubeonclient$texture().getWidth(0) - 0.01F);
            int dy = Math.round(accessor.cubeonclient$v0() * accessor.cubeonclient$texture().getHeight(0) - 0.01F);
            if (image.isClosed()
               || image.format() != Format.RGBA
               || w <= 0
               || h <= 0
               || dx < 0
               || dy < 0
               || w > 256
               || h > 256
               || dx + w > accessor.cubeonclient$texture().getWidth(0)
               || dy + h > accessor.cubeonclient$texture().getHeight(0)
               || glyphCount >= 4096
               || pixelCount + w * h > 1048576) {
               return;
            }

            if (SHEETS.size() >= 64 && !SHEETS.containsKey(accessor.cubeonclient$texture())) {
               return;
            }

            HashMap<FastPulseFontPixels.Region, int[]> sheet = SHEETS.computeIfAbsent(accessor.cubeonclient$texture(), ignoredx -> new HashMap<>());
            FastPulseFontPixels.Region region = new FastPulseFontPixels.Region(dx, dy, w, h);
            if (sheet.containsKey(region)) {
               return;
            }

            int[] pixels = new int[w * h];

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  pixels[y * w + x] = image.getPixel(sx + x, sy + y);
               }
            }

            sheet.put(region, pixels);
            pixelCount += pixels.length;
            glyphCount++;
            captured++;
         } catch (ReflectiveOperationException | RuntimeException ignored) {
            errors++;
         }
      } else {
         if (FastPulseTextBaking.capturesPixels()) {
            unsupported++;
         }
      }
   }

   public static int[] region(GpuTextureView texture, int x, int y, int width, int height) {
      HashMap<FastPulseFontPixels.Region, int[]> sheet = SHEETS.get(texture);
      return sheet == null ? null : sheet.get(new FastPulseFontPixels.Region(x, y, width, height));
   }

   private record Region(int x, int y, int width, int height) {
   }
}
