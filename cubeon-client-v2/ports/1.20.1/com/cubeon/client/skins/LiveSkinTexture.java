package com.cubeon.client.skins;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

public final class LiveSkinTexture {
   private static final ResourceLocation ID = ResourceLocation.tryParse("cubeon-client:live_skin");
   private static long uploaded;
   private static long failed;

   private LiveSkinTexture() {
   }

   public static ResourceLocation texture() {
      LiveSkin.Applied skin = LiveSkin.get();
      if (skin == null || skin.revision() == failed) {
         return null;
      }

      if (uploaded != skin.revision()) {
         try {
            NativeImage image = NativeImage.read(skin.png());
            DynamicTexture texture = new DynamicTexture(image);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
            uploaded = skin.revision();
         } catch (Exception error) {
            failed = skin.revision();
            LoggerFactory.getLogger("Cubeon skins").warn("Couldn't upload selected skin", error);
            return null;
         }
      }

      return ID;
   }
}
