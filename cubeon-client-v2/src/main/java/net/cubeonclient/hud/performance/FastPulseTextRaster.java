package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;

public final class FastPulseTextRaster {
   private FastPulseTextRaster() {
   }

   public static List<FastPulseTextRaster.Layer> compose(List<FastPulseTextRaster.Tile> tiles) {
      if (tiles.size() >= 2 && tiles.size() <= 512) {
         int density = tiles.get(0).density();
         if (density != 1 && density != 2 && density != 4) {
            return null;
         }

         float left = Float.POSITIVE_INFINITY;
         float top = left;
         float right = -left;
         float bottom = -left;

         for (FastPulseTextRaster.Tile t : tiles) {
            if (!Float.isFinite(t.x())
               || !Float.isFinite(t.y())
               || !Float.isFinite(t.z())
               || t.density() != density
               || t.width() < 1
               || t.height() < 1
               || t.width() > 256
               || t.height() > 256
               || t.pixels().length != t.width() * t.height()) {
               return null;
            }

            left = Math.min(left, t.x());
            top = Math.min(top, t.y());
            right = Math.max(right, t.x() + (float)t.width() / density);
            bottom = Math.max(bottom, t.y() + (float)t.height() / density);
         }

         float fw = (right - left) * density;
         float fh = (bottom - top) * density;
         if (integral(fw) && integral(fh) && !(fw > 508.0F) && !(fh > 124.0F)) {
            int width = Math.round(fw);
            int height = Math.round(fh);
            if (width >= 1 && height >= 1) {
               LinkedHashMap<Float, int[]> layers = new LinkedHashMap<>();
               List<Float> depths = new ArrayList<>();

               for (FastPulseTextRaster.Tile t : tiles) {
                  float ox = (t.x() - left) * density;
                  float oy = (t.y() - top) * density;
                  if (!integral(ox) || !integral(oy)) {
                     return null;
                  }

                  if (!layers.containsKey(t.z())) {
                     if (layers.size() == 4) {
                        return null;
                     }

                     layers.put(t.z(), new int[width * height]);
                     depths.add(t.z());
                  }

                  int order = depths.indexOf(t.z());
                  int[] dest = layers.get(t.z());

                  for (int y = 0; y < t.height(); y++) {
                     for (int x = 0; x < t.width(); x++) {
                        int source = t.pixels()[y * t.width() + x];
                        int alpha = source >>> 24;
                        if (alpha != 0 && alpha != 255) {
                           return null;
                        }

                        if (alpha != 0) {
                           for (int shift = 0; shift < 24; shift += 8) {
                              int sample = source >>> shift & 0xFF;
                              int tint = t.color() >>> shift & 0xFF;
                              if (sample != 0 && sample != 255 && tint != 0 && tint != 255) {
                                 return null;
                              }
                           }

                           int color = multiply(source, t.color());
                           if (color >>> 24 != 0) {
                              int index = (Math.round(oy) + y) * width + Math.round(ox) + x;
                              if (index < 0 || index >= dest.length) {
                                 return null;
                              }

                              for (int later = order + 1; later < depths.size(); later++) {
                                 if (layers.get(depths.get(later))[index] >>> 24 != 0) {
                                    return null;
                                 }
                              }

                              if (dest[index] >>> 24 != 0 && (color >>> 24 != 255 || dest[index] >>> 24 != 255)) {
                                 return null;
                              }

                              dest[index] = color;
                           }
                        }
                     }
                  }
               }

               if (layers.size() >= tiles.size()) {
                  return null;
               }

               List<FastPulseTextRaster.Layer> result = new ArrayList<>();

               for (Entry<Float, int[]> entry : layers.entrySet()) {
                  result.add(new FastPulseTextRaster.Layer(left, top, entry.getKey(), width, height, density, entry.getValue()));
               }

               return List.copyOf(result);
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean integral(float value) {
      return Float.isFinite(value) && Math.abs(value - Math.round(value)) < 1.0E-4F;
   }

   public static int multiply(int pixel, int color) {
      int out = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         out |= (pixel >>> shift & 0xFF) * (color >>> shift & 0xFF) / 255 << shift;
      }

      return out;
   }

   public record Layer(float x, float y, float z, int width, int height, int density, int[] pixels) {
   }

   public record Tile(float x, float y, float z, int width, int height, int density, int color, int[] pixels) {
   }
}
