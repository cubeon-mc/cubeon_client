package com.cubeon.client.skins;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

public final class RemoteSkinTexture {
   private static final LinkedHashMap<String, RemoteSkinTexture.Entry> CACHE = new LinkedHashMap<>(128, 0.75F, true);

   private RemoteSkinTexture() {
   }

   public static synchronized ResourceLocation texture(String username, RemoteSkins.Skin skin) {
      if (username != null && skin != null) {
         String key = username.toLowerCase(Locale.ROOT);
         RemoteSkinTexture.Entry found = CACHE.get(key);
         if (found != null && found.id.equals(skin.id())) {
            return found.texture;
         }

         ResourceLocation id = ResourceLocation.tryParse("cubeon-client:peer_skin/" + key);

         try {
            NativeImage image = NativeImage.read(skin.png());
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            CACHE.put(key, new RemoteSkinTexture.Entry(skin.id(), id));
            trim();
            return id;
         } catch (Exception error) {
            CACHE.put(key, new RemoteSkinTexture.Entry(skin.id(), null));
            trim();
            LoggerFactory.getLogger("Cubeon skins").warn("Couldn't upload peer skin for {}", username, error);
            return null;
         }
      } else {
         return null;
      }
   }

   private static void trim() {
      while (CACHE.size() > 128) {
         CACHE.remove(CACHE.keySet().iterator().next());
      }
   }

   private record Entry(String id, ResourceLocation texture) {
   }
}
