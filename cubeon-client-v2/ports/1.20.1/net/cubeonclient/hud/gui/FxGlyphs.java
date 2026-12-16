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
      private final org.lwjgl.stb.STBTTFontinfo face;
      private final ByteBuffer fontMemory;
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
         byte[] bytes = FxGlyphs.files.apply("font/" + font + ".ttf");
         this.fontMemory = MemoryUtil.memAlloc(bytes.length);
         this.fontMemory.put(bytes).flip();
         this.face = org.lwjgl.stb.STBTTFontinfo.create();
         if (!org.lwjgl.stb.STBTruetype.stbtt_InitFont(this.face, this.fontMemory)) throw new IllegalStateException("Cannot open " + font);
         this.unitsPerEm = 1.0f / org.lwjgl.stb.STBTruetype.stbtt_ScaleForMappingEmToPixels(this.face, 1.0f);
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
         if (org.lwjgl.stb.STBTruetype.stbtt_FindGlyphIndex(face, code) == 0) return Float.NaN;
         try (var stack = MemoryStack.stackPush()) {
            var advance=stack.mallocInt(1);var bearing=stack.mallocInt(1);
            org.lwjgl.stb.STBTruetype.stbtt_GetCodepointHMetrics(face,code,advance,bearing);
            return advance.get(0)/unitsPerEm;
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
         if (org.lwjgl.stb.STBTruetype.stbtt_FindGlyphIndex(face,code) == 0) return null;
         try (var stack=MemoryStack.stackPush()) {
            var w=stack.mallocInt(1);var h=stack.mallocInt(1);var x=stack.mallocInt(1);var y=stack.mallocInt(1);
            float scale=org.lwjgl.stb.STBTruetype.stbtt_ScaleForMappingEmToPixels(face,size);
            ByteBuffer bitmap=org.lwjgl.stb.STBTruetype.stbtt_GetCodepointBitmapSubpixel(face,scale,scale,phase/4.0f,0,code,w,h,x,y);
            if(bitmap==null)return null;
            try {
               byte[] alpha=new byte[w.get(0)*h.get(0)];
               for(int i=0;i<alpha.length;i++){float v=(bitmap.get(i)&255)/255f;alpha[i]=(byte)Math.round(255*(1-(1-v)*(1-0.6f*v)));}
               return new FxGlyphs.Bitmap(w.get(0),h.get(0),x.get(0),-y.get(0),alpha);
            }finally{org.lwjgl.stb.STBTruetype.stbtt_FreeBitmap(bitmap);}
         }
      }
   }
}
