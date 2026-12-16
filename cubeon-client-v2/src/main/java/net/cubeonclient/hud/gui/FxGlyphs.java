package net.cubeonclient.hud.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;

final class FxGlyphs {
   static final int PHASES = 4;
   private static final float FIRMER = 0.6F;
   private static final int FIRST = 32;
   private static final int LAST = 126;
   private static final int SPAN = 95;
   static Function<String, byte[]> files = FxGlyphs::bundled;
   private static long library;
   private static final FxGlyphs.Face[] FACES = new FxGlyphs.Face[3];

   private FxGlyphs() {
   }

   static FxGlyphs.Face face(boolean bold) {
      int index = bold ? 1 : 0;
      if (FACES[index] == null) {
         FACES[index] = new FxGlyphs.Face(index, bold ? "inter-bold" : "inter-semibold", bold ? "kern-bold" : "kern-semibold", true);
      }

      return FACES[index];
   }

   static FxGlyphs.Face icons() {
      if (FACES[2] == null) {
         FACES[2] = new FxGlyphs.Face(2, "material-symbols-rounded-filled", null, false);
      }

      return FACES[2];
   }

   static boolean digit(int code) {
      return code >= 48 && code <= 57;
   }

   static float width(String text, boolean bold, int size) {
      return width(face(bold), text, size, 0.0F, false);
   }

   static float width(FxGlyphs.Face face, String text, int size, float tracking, boolean tabular) {
      float pen = 0.0F;
      int previous = -1;
      int i = 0;

      while (i < text.length()) {
         int code = text.codePointAt(i);
         i += Character.charCount(code);
         float advance = face.advance(code);
         if (Float.isNaN(advance)) {
            return Float.NaN;
         }

         if (previous != -1 && tracking != 0.0F) {
            pen += tracking * size;
         }

         if (tabular && digit(code)) {
            pen += face.digitCell() * size;
         } else {
            pen += (face.spacing(previous, code, tabular) + advance) * size;
         }

         previous = code;
      }

      return pen;
   }

   private static void check(int error, String doing) {
      if (error != 0) {
         throw new IllegalStateException("Font library error " + error + " while " + doing);
      }
   }

   private static byte[] bundled(String path) {
      try (InputStream in = FxGlyphs.class.getResourceAsStream("/assets/cubeon-client/" + path)) {
         if (in == null) {
            throw new IllegalStateException("Missing bundled file " + path);
         } else {
            return in.readAllBytes();
         }
      } catch (IOException e) {
         throw new IllegalStateException("Cannot read bundled file " + path, e);
      }
   }

   static final class Bitmap {
      final int width;
      final int height;
      final int left;
      final int top;
      final byte[] alpha;

      Bitmap(int width, int height, int left, int top, byte[] alpha) {
         this.width = width;
         this.height = height;
         this.left = left;
         this.top = top;
         this.alpha = alpha;
      }
   }

   static final class Face {
      final int index;
      private final boolean hinted;
      private final FT_Face face;
      private final float unitsPerEm;
      private final float[] common = new float[95];
      private final boolean[] commonKnown = new boolean[95];
      private final Map<Integer, Float> rare = new HashMap<>();
      private final float[] pairs = new float[9025];
      private int currentSize = -1;
      private float digitCell = -1.0F;

      private Face(int index, String font, String kerning, boolean hinted) {
         this.index = index;
         this.hinted = hinted;
         if (FxGlyphs.library == 0L) {
            MemoryStack stack = MemoryStack.stackPush();

            try {
               PointerBuffer out = stack.mallocPointer(1);
               FxGlyphs.check(FreeType.FT_Init_FreeType(out), "starting the font library");
               FxGlyphs.library = out.get(0);
            } catch (Throwable var18) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable var16) {
                     var18.addSuppressed(var16);
                  }
               }

               throw var18;
            }

            if (stack != null) {
               stack.close();
            }
         }

         byte[] bytes = FxGlyphs.files.apply("font/" + font + ".ttf");
         ByteBuffer memory = MemoryUtil.memAlloc(bytes.length);
         memory.put(bytes).flip();
         MemoryStack stack = MemoryStack.stackPush();

         try {
            PointerBuffer out = stack.mallocPointer(1);
            FxGlyphs.check(FreeType.FT_New_Memory_Face(FxGlyphs.library, memory, 0L, out), "opening " + font);
            this.face = FT_Face.create(out.get(0));
         } catch (Throwable var17) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var15) {
                  var17.addSuppressed(var15);
               }
            }

            throw var17;
         }

         if (stack != null) {
            stack.close();
         }

         this.unitsPerEm = Math.max(1, this.face.units_per_EM());
         String table = kerning == null ? "" : new String(FxGlyphs.files.apply("fx/" + kerning + ".txt"), StandardCharsets.UTF_8);

         for (String line : table.split("\n")) {
            String[] parts = line.trim().split(" ");
            if (parts.length == 3) {
               int a = Integer.parseInt(parts[0]) - 32;
               int b = Integer.parseInt(parts[1]) - 32;
               if (a >= 0 && a < 95 && b >= 0 && b < 95) {
                  this.pairs[a * 95 + b] = Integer.parseInt(parts[2]) / 10000.0F;
               }
            }
         }
      }

      float advance(int code) {
         int slot = code - 32;
         if (slot >= 0 && slot < 95) {
            if (!this.commonKnown[slot]) {
               this.common[slot] = this.measure(code);
               this.commonKnown[slot] = true;
            }

            return this.common[slot];
         } else {
            Float known = this.rare.get(code);
            if (known == null) {
               known = this.measure(code);
               this.rare.put(code, known);
            }

            return known;
         }
      }

      private float measure(int code) {
         int glyph = FreeType.FT_Get_Char_Index(this.face, code);
         if (glyph == 0) {
            return Float.NaN;
         } else {
            return FreeType.FT_Load_Glyph(this.face, glyph, 1) != 0 ? Float.NaN : (float)this.face.glyph().advance().x() / this.unitsPerEm;
         }
      }

      float kern(int before, int after) {
         int a = before - 32;
         int b = after - 32;
         return a >= 0 && a < 95 && b >= 0 && b < 95 ? this.pairs[a * 95 + b] : 0.0F;
      }

      float spacing(int before, int after, boolean tabular) {
         return !tabular || !FxGlyphs.digit(before) && !FxGlyphs.digit(after) ? this.kern(before, after) : 0.0F;
      }

      float digitCell() {
         if (this.digitCell < 0.0F) {
            float widest = 0.0F;

            for (int code = 48; code <= 57; code++) {
               float advance = this.advance(code);
               if (!Float.isNaN(advance)) {
                  widest = Math.max(widest, advance);
               }
            }

            this.digitCell = widest;
         }

         return this.digitCell;
      }

      FxGlyphs.Bitmap draw(int code, int size, int phase) {
         int glyph = FreeType.FT_Get_Char_Index(this.face, code);
         if (glyph == 0) {
            return null;
         }

         if (size != this.currentSize) {
            FxGlyphs.check(FreeType.FT_Set_Pixel_Sizes(this.face, size, size), "sizing the font");
            this.currentSize = size;
         }

         MemoryStack stack = MemoryStack.stackPush();

         Object var20;
         label103: {
            Object var22;
            label104: {
               FxGlyphs.Bitmap var23;
               label105: {
                  Object pixels;
                  try {
                     FT_Vector shift = FT_Vector.malloc(stack);
                     shift.x(Math.round(phase * 64.0F / 4.0F));
                     shift.y(0L);
                     FreeType.FT_Set_Transform(this.face, null, shift);
                     int failed = FreeType.FT_Load_Glyph(this.face, glyph, this.hinted ? 8 : 10);
                     FT_GlyphSlot slot = this.face.glyph();
                     if (failed == 0) {
                        failed = FreeType.FT_Render_Glyph(slot, 0);
                     }

                     FreeType.FT_Set_Transform(this.face, null, null);
                     if (failed != 0) {
                        var20 = null;
                        break label103;
                     }

                     FT_Bitmap bitmap = slot.bitmap();
                     int w = bitmap.width();
                     int h = bitmap.rows();
                     int pitch = bitmap.pitch();
                     if (w > 0 && h > 0 && pitch >= w) {
                        ByteBuffer pixelsx = bitmap.buffer(pitch * h);
                        if (pixelsx == null) {
                           var22 = null;
                           break label104;
                        }

                        byte[] alpha = new byte[w * h];

                        for (int y = 0; y < h; y++) {
                           for (int x = 0; x < w; x++) {
                              float a = (pixelsx.get(y * pitch + x) & 0xFF) / 255.0F;
                              alpha[y * w + x] = (byte)Math.round(255.0F * (1.0F - (1.0F - a) * (1.0F - 0.6F * a)));
                           }
                        }

                        var23 = new FxGlyphs.Bitmap(w, h, slot.bitmap_left(), slot.bitmap_top(), alpha);
                        break label105;
                     }

                     pixels = null;
                  } catch (Throwable var19) {
                     if (stack != null) {
                        try {
                           stack.close();
                        } catch (Throwable var18) {
                           var19.addSuppressed(var18);
                        }
                     }

                     throw var19;
                  }

                  if (stack != null) {
                     stack.close();
                  }

                  return (FxGlyphs.Bitmap)pixels;
               }

               if (stack != null) {
                  stack.close();
               }

               return var23;
            }

            if (stack != null) {
               stack.close();
            }

            return (FxGlyphs.Bitmap)var22;
         }

         if (stack != null) {
            stack.close();
         }

         return (FxGlyphs.Bitmap)var20;
      }
   }
}
