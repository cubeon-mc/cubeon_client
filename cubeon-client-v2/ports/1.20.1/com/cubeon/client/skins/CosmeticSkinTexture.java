package com.cubeon.client.skins;

import com.cubeon.client.cosmetics.CosmeticSelection;
import com.cubeon.client.cosmetics.CosmeticSkinCoverage;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.LoggerFactory;

public final class CosmeticSkinTexture {
   private static final LinkedHashMap<CosmeticSkinTexture.PlayerKey, CosmeticSkinTexture.Entry> CACHE = new LinkedHashMap<>(128, 0.75F, true);
   private static Object world;
   private static long serial;
   private static long pixels;

   private CosmeticSkinTexture() {
   }

   public static ResourceLocation texture(ResourceLocation source, Object player, CosmeticSelection.Items selected, boolean slim) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && source != null) {
         if (world != client.level) {
            clear();
            world = client.level;
         }

         CosmeticSkinCoverage.Pixels mask = CosmeticSkinCoverage.pixels(selected, slim);
         CosmeticSkinTexture.PlayerKey key = new CosmeticSkinTexture.PlayerKey(player);
         if (mask.empty()) {
            discard(key);
            return source;
         }

         TextureManager textures = client.getTextureManager();
         AbstractTexture original = textures.getTexture(source);
         NativeImage image = original instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
         if (image == null && CosmeticSkinCoverage.retainedImage(original) instanceof NativeImage retained) {
            image = retained;
         }

         CosmeticSkinTexture.Entry found = CACHE.get(key);
         if (found == null
            || !source.equals(found.source)
            || original != found.sourceTexture
            || image != found.image
            || !mask.equals(found.mask)
            || found.output == null && System.nanoTime() >= found.retry) {
            discard(key);
            boolean owned = false;
            NativeImage borrowed = image;
            NativeImage copy = null;

            try {
               if (image == null) {
                  Optional<Resource> resource = client.getResourceManager().getResource(source);
                  if (resource.isPresent()) {
                     try (InputStream input = resource.get().open()) {
                        image = NativeImage.read(input);
                        owned = true;
                     }
                  }
               }

               if (image != null
                  && image.getWidth() >= 64
                  && image.getWidth() <= 2048
                  && image.getWidth() % 64 == 0
                  && (image.getHeight() == image.getWidth() || image.getHeight() == image.getWidth() / 2)) {
                  int width = image.getWidth();
                  int height = image.getHeight();
                  copy = new NativeImage(image.format(), width, height, false);
                  copy.copyFrom(image);

                  for (int y = 0; y < height; y++) {
                     for (int x = 0; x < width; x++) {
                        if (mask.covered(x, y, width, height)) {
                           copy.fillRect(x, y, 1, 1, 0);
                        }
                     }
                  }

                  ResourceLocation id = ResourceLocation.tryParse("cubeon-client:covered_skin/" + Long.toUnsignedString(++serial));
                  textures.register(id, new DynamicTexture(copy));
                  copy = null;
                  remember(key, new CosmeticSkinTexture.Entry(source, original, borrowed, mask, id, 0L, (long)width * height));
                  return id;
               } else {
                  remember(key, new CosmeticSkinTexture.Entry(source, original, borrowed, mask, null, System.nanoTime() + 1000000000L, 0L));
                  return source;
               }
            } catch (Exception error) {
               remember(key, new CosmeticSkinTexture.Entry(source, original, borrowed, mask, null, Long.MAX_VALUE, 0L));
               LoggerFactory.getLogger("Cubeon skins").warn("Couldn't trim skin beneath cosmetics", error);
               return source;
            } finally {
               if (copy != null) {
                  copy.close();
               }

               if (owned && image != null) {
                  image.close();
               }
            }
         } else {
            return found.output == null ? source : found.output;
         }
      } else {
         return source;
      }
   }

   private static void remember(CosmeticSkinTexture.PlayerKey key, CosmeticSkinTexture.Entry entry) {
      CACHE.put(key, entry);
      pixels = pixels + entry.pixels;

      while (CACHE.size() > 128 || pixels > 16777216L) {
         discard(CACHE.keySet().iterator().next());
      }
   }

   private static void discard(CosmeticSkinTexture.PlayerKey key) {
      CosmeticSkinTexture.Entry removed = CACHE.remove(key);
      if (removed != null) {
         pixels = pixels - removed.pixels;
         if (removed.output != null) {
            Minecraft.getInstance().getTextureManager().release(removed.output);
         }
      }
   }

   private static void clear() {
      while (!CACHE.isEmpty()) {
         discard(CACHE.keySet().iterator().next());
      }
   }

   private record Entry(
      ResourceLocation source, Object sourceTexture, NativeImage image, CosmeticSkinCoverage.Pixels mask, ResourceLocation output, long retry, long pixels
   ) {
   }

   private record PlayerKey(Object player) {
      @Override
      public boolean equals(Object other) {
         return other instanceof CosmeticSkinTexture.PlayerKey key && this.player == key.player;
      }

      @Override
      public int hashCode() {
         return System.identityHashCode(this.player);
      }
   }
}
