package com.cubeon.client.skins;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

public final class LiveCapeTexture {
   private static final ResourceLocation ID = ResourceLocation.tryParse("cubeon-client:live_cape");
   private static long uploaded;
   private static long failed;
   private static int shown = -1;
   private static DynamicTexture texture;

   private LiveCapeTexture() {
   }

   private static void clear() {
      if (texture != null) {
         Minecraft.getInstance().getTextureManager().release(ID);
      }

      texture = null;
      uploaded = 0L;
      shown = -1;
   }

   public static ResourceLocation texture() {
      CapeAnimation.Applied cape = LiveCape.get();
      if (cape != null && !cape.hidden()) {
         if (cape.revision() == failed) {
            return null;
         }

         int frame = cape.index(System.nanoTime());
         if (uploaded != cape.revision() || shown != frame) {
            NativeImage image = null;

            try {
               if (uploaded != cape.revision()) {
                  clear();
               }

               image = NativeImage.read(cape.frame(frame));
               if (texture == null) {
                  DynamicTexture created = new DynamicTexture(image);
                  texture = created;
                  image = null;
                  Minecraft.getInstance().getTextureManager().register(ID, created);
               } else {
                  texture.setPixels(image);
                  image = null;
                  texture.upload();
               }

               uploaded = cape.revision();
               shown = frame;
            } catch (Exception error) {
               if (image != null) {
                  image.close();
               }

               clear();
               failed = cape.revision();
               LoggerFactory.getLogger("Cubeon capes").warn("Couldn't upload selected cape", error);
               return null;
            }
         }

         return ID;
      } else {
         clear();
         return null;
      }
   }
}
