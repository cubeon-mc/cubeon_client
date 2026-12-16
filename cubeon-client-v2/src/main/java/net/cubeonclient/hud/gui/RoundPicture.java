package net.cubeonclient.hud.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

public final class RoundPicture {
   private static final int FINE = 1024;
   private final Identifier source;
   private final Identifier id;
   private final String label;
   private boolean made;
   private int madeW;
   private int madeH;
   private int madeRadius;
   private boolean failed;
   private boolean zoomable;
   private final Identifier wholeId;
   private int[] whole;
   private final Identifier cornersId;
   private DynamicTexture corners;
   private int[] disc;
   private float cornersZoom;

   public RoundPicture(Identifier source, String name) {
      this.source = source;
      this.id = Identifier.fromNamespaceAndPath(source.getNamespace(), "dynamic/round_" + name);
      this.wholeId = Identifier.fromNamespaceAndPath(source.getNamespace(), "dynamic/round_" + name + "_whole");
      this.cornersId = Identifier.fromNamespaceAndPath(source.getNamespace(), "dynamic/round_" + name + "_corners");
      this.label = "CubeOnClient round picture " + name;
   }

   public RoundPicture zoomable() {
      this.zoomable = true;
      return this;
   }

   public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int alpha) {
      this.draw(g, x, y, w, h, radius, alpha, 1.0F);
   }

   public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int alpha, float zoom) {
      if (!this.failed && alpha > 0 && w > 0 && h > 0) {
         int[] box = Fx.pixels(g, x, y, w, h);
         int pw = Math.max(1, box[2]);
         int ph = Math.max(1, box[3]);
         int r = Fx.cornerPixels(g, radius, pw, ph);
         if (this.made && pw == this.madeW && ph == this.madeH && r == this.madeRadius || this.make(pw, ph, r)) {
            int color = Math.min(255, alpha) << 24 | 16777215;
            g.pose().pushMatrix();
            Fx.pixelSpace(g);
            if (this.whole == null || zoom <= 1.0005F || !this.enlarged(g, box[0], box[1], pw, ph, r, color, zoom)) {
               g.blit(RenderPipelines.GUI_TEXTURED, this.id, box[0], box[1], 0.0F, 0.0F, pw, ph, pw, ph, color);
            }

            g.pose().popMatrix();
         }
      }
   }

   private boolean enlarged(GuiGraphicsExtractor g, int x0, int y0, int pw, int ph, int r, int color, float zoom) {
      if (r > 0 && Math.abs(zoom - this.cornersZoom) > 2.0E-5F) {
         try {
            this.fillCorners(pw, ph, r, zoom);
         } catch (RuntimeException e) {
            this.whole = null;
            LoggerFactory.getLogger("CubeOnClient").warn("{} is no longer enlarged", this.label, e);
            return false;
         }
      }

      this.part(g, x0, y0, pw, ph, 0, r, pw, ph - r, zoom, color);
      if (r > 0) {
         this.part(g, x0, y0, pw, ph, r, 0, pw - r, r, zoom, color);
         this.part(g, x0, y0, pw, ph, r, ph - r, pw - r, ph, zoom, color);
         int d = r * 2;
         g.blit(RenderPipelines.GUI_TEXTURED, this.cornersId, x0, y0, 0.0F, 0.0F, r, r, d, d, color);
         g.blit(RenderPipelines.GUI_TEXTURED, this.cornersId, x0 + pw - r, y0, r, 0.0F, r, r, d, d, color);
         g.blit(RenderPipelines.GUI_TEXTURED, this.cornersId, x0, y0 + ph - r, 0.0F, r, r, r, d, d, color);
         g.blit(RenderPipelines.GUI_TEXTURED, this.cornersId, x0 + pw - r, y0 + ph - r, r, r, r, r, d, d, color);
      }

      return true;
   }

   private static float from(float at, int size, float zoom) {
      return size / 2.0F + (at - size / 2.0F) / zoom;
   }

   private void part(GuiGraphicsExtractor g, int x0, int y0, int pw, int ph, int left, int top, int right, int bottom, float zoom, int color) {
      if (right > left && bottom > top) {
         float u0 = from(left, pw, zoom);
         float v0 = from(top, ph, zoom);
         g.blit(
            RenderPipelines.GUI_TEXTURED,
            this.wholeId,
            x0 + left,
            y0 + top,
            u0 * 1024.0F,
            v0 * 1024.0F,
            right - left,
            bottom - top,
            Math.round((from(right, pw, zoom) - u0) * 1024.0F),
            Math.round((from(bottom, ph, zoom) - v0) * 1024.0F),
            pw * 1024,
            ph * 1024,
            color
         );
      }
   }

   private void fillCorners(int pw, int ph, int r, float zoom) {
      NativeImage image = this.corners.getPixels();
      int d = r * 2;

      for (int v = 0; v < d; v++) {
         float sy = from((v < r ? v : ph - d + v) + 0.5F, ph, zoom);

         for (int u = 0; u < d; u++) {
            int solid = this.disc[v * d + u];
            if (solid == 0) {
               image.setPixel(u, v, 0);
            } else {
               float sx = from((u < r ? u : pw - d + u) + 0.5F, pw, zoom);
               image.setPixel(u, v, solid << 24 | blended(this.whole, pw, ph, sx, sy) & 16777215);
            }
         }
      }

      this.corners.upload();
      this.cornersZoom = zoom;
   }

   private boolean make(int pw, int ph, int r) {
      Minecraft mc = Minecraft.getInstance();
      this.whole = null;
      this.corners = null;
      this.disc = null;

      try {
         NativeImage picture = read(mc, this.source);

         boolean var25;
         try {
            NativeImage circle = r > 0 ? read(mc, Fx.circlePicture(r)) : null;

            try {
               int sw = picture.getWidth();
               int sh = picture.getHeight();
               int[] pixels = picture.getPixels();
               float scale = Math.max((float)pw / sw, (float)ph / sh);
               float left = (sw - pw / scale) / 2.0F;
               float top = (sh - ph / scale) / 2.0F;
               int[] kept = this.zoomable ? new int[pw * ph] : null;
               NativeImage copy = new NativeImage(Format.RGBA, pw, ph, false);

               try {
                  for (int y = 0; y < ph; y++) {
                     for (int x = 0; x < pw; x++) {
                        int solid = circle == null ? 255 : solidAt(circle, r, pw, ph, x, y);
                        int rgb = solid == 0 && kept == null ? 0 : areaColor(pixels, sw, sh, left + (x + 0.5F) / scale, top + (y + 0.5F) / scale, 1.0F / scale);
                        if (kept != null) {
                           kept[y * pw + x] = rgb;
                        }

                        copy.setPixel(x, y, solid == 0 ? 0 : solid << 24 | rgb);
                     }
                  }

                  mc.getTextureManager().register(this.id, new DynamicTexture(() -> this.label, copy));
               } catch (RuntimeException e) {
                  copy.close();
                  throw e;
               }

               this.made = true;
               this.madeW = pw;
               this.madeH = ph;
               this.madeRadius = r;
               if (kept != null) {
                  this.makeEnlargeable(mc, kept, circle, pw, ph, r);
               }

               var25 = true;
            } catch (Throwable var22) {
               if (circle != null) {
                  try {
                     circle.close();
                  } catch (Throwable var20) {
                     var22.addSuppressed(var20);
                  }
               }

               throw var22;
            }

            if (circle != null) {
               circle.close();
            }
         } catch (Throwable var23) {
            if (picture != null) {
               try {
                  picture.close();
               } catch (Throwable var19) {
                  var23.addSuppressed(var19);
               }
            }

            throw var23;
         }

         if (picture != null) {
            picture.close();
         }

         return var25;
      } catch (IOException | RuntimeException e) {
         this.failed = true;
         LoggerFactory.getLogger("CubeOnClient").warn("Could not cut {} to a round box; it is left out", this.source, e);
         return false;
      }
   }

   private void makeEnlargeable(Minecraft mc, int[] kept, NativeImage circle, int pw, int ph, int r) {
      try {
         NativeImage all = new NativeImage(Format.RGBA, pw, ph, false);

         try {
            for (int y = 0; y < ph; y++) {
               for (int x = 0; x < pw; x++) {
                  all.setPixel(x, y, 0xFF000000 | kept[y * pw + x]);
               }
            }

            mc.getTextureManager().register(this.wholeId, new RoundPicture.Smooth(this.label + ", whole", all));
         } catch (RuntimeException e) {
            all.close();
            throw e;
         }

         if (r > 0) {
            int d = r * 2;
            int[] solid = new int[d * d];

            for (int v = 0; v < d; v++) {
               for (int u = 0; u < d; u++) {
                  solid[v * d + u] = circle.getPixel(u, v) >>> 24;
               }
            }

            DynamicTexture cut = new DynamicTexture(() -> this.label + ", corners", d, d, true);
            mc.getTextureManager().register(this.cornersId, cut);
            this.disc = solid;
            this.corners = cut;
         }

         this.cornersZoom = 0.0F;
         this.whole = kept;
      } catch (RuntimeException e) {
         this.whole = null;
         LoggerFactory.getLogger("CubeOnClient").warn("{} cannot be enlarged; it is drawn as always", this.label, e);
      }
   }

   private static NativeImage read(Minecraft mc, Identifier picture) throws IOException {
      try (InputStream in = mc.getResourceManager().open(picture)) {
         return NativeImage.read(in);
      }
   }

   private static int solidAt(NativeImage circle, int r, int pw, int ph, int x, int y) {
      boolean leftSide = x < r;
      boolean rightSide = x >= pw - r;
      boolean topSide = y < r;
      boolean bottomSide = y >= ph - r;
      if ((leftSide || rightSide) && (topSide || bottomSide)) {
         int u = leftSide ? x : x - pw + r * 2;
         int v = topSide ? y : y - ph + r * 2;
         return circle.getPixel(u, v) >>> 24;
      } else {
         return 255;
      }
   }

   private static int areaColor(int[] pixels, int w, int h, float u, float v, float span) {
      float q = span / 4.0F;
      int red = 0;
      int green = 0;
      int blue = 0;

      for (int i = 0; i < 4; i++) {
         int c = blended(pixels, w, h, u + ((i & 1) == 0 ? -q : q), v + (i < 2 ? -q : q));
         red += c >> 16 & 0xFF;
         green += c >> 8 & 0xFF;
         blue += c & 0xFF;
      }

      return (red + 2) / 4 << 16 | (green + 2) / 4 << 8 | (blue + 2) / 4;
   }

   private static int blended(int[] pixels, int w, int h, float u, float v) {
      float fx = Math.max(0.0F, Math.min(w - 1.0F, u - 0.5F));
      float fy = Math.max(0.0F, Math.min(h - 1.0F, v - 0.5F));
      int x0 = (int)fx;
      int y0 = (int)fy;
      int x1 = Math.min(w - 1, x0 + 1);
      int y1 = Math.min(h - 1, y0 + 1);
      float tx = fx - x0;
      float ty = fy - y0;
      int upper = Fx.mix(pixels[y0 * w + x0], pixels[y0 * w + x1], tx);
      int lower = Fx.mix(pixels[y1 * w + x0], pixels[y1 * w + x1], tx);
      return Fx.mix(upper, lower, ty);
   }

   private static final class Smooth extends DynamicTexture {
      Smooth(String label, NativeImage image) {
         super(() -> label, image);
         this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      }
   }
}
