package net.cubeonclient.hud.gui;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import net.cubeonclient.hud.mixin.client.TextureManagerAccessor;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.renderer.texture.SimpleTexture;

import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

public final class PicturesAhead {
   private static final ConcurrentLinkedQueue<PicturesAhead.Read> READ = new ConcurrentLinkedQueue<>();
   private static final Set<ResourceLocation> ASKED = ConcurrentHashMap.newKeySet();
   private static final Set<ResourceLocation> CANCELLED = ConcurrentHashMap.newKeySet();
   private static final int LARGE = 262144;
   private static final int SMALL_PER_FRAME = 4;
   private static ExecutorService worker;
   private static boolean broken;

   private PicturesAhead() {
   }

   public static boolean idle() {
      return ASKED.isEmpty();
   }

   public static void request(ResourceLocation id) {
      request(id, SimpleTexture::new);
   }

   public static void request(ResourceLocation id, Function<ResourceLocation, SimpleTexture> make) {
      if (!broken && id != null) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!mc.isSameThread()) {
               return;
            }

            CANCELLED.remove(id);
            if (ASKED.contains(id) || loaded(mc.getTextureManager(), id)) {
               return;
            }

            SimpleTexture texture = make.apply(id);
            ResourceManager files = mc.getResourceManager();
            ASKED.add(id);

            try {
               worker().execute(() -> {
                  com.mojang.blaze3d.platform.NativeImage contents = null;

                  try {
                     try(var input=files.open(id)){contents=com.mojang.blaze3d.platform.NativeImage.read(input);}
                  } catch (Throwable var5) {
                  }

                  READ.add(new PicturesAhead.Read(id, texture, contents));
               });
            } catch (RuntimeException rejected) {
               ASKED.remove(id);
            }
         } catch (Throwable failure) {
            giveUp(failure);
         }
      }
   }

   public static void finish() {
      Minecraft mc = Minecraft.getInstance();
      int sent = 0;

      PicturesAhead.Read read;
      while (sent < 4 && (read = READ.poll()) != null) {
         ASKED.remove(read.id());
         boolean unwanted = CANCELLED.remove(read.id());
         com.mojang.blaze3d.platform.NativeImage contents = read.contents();
         if (contents != null) {
            boolean applied = false;

            try {
               TextureManager textures = mc.getTextureManager();
               if (!broken && !unwanted && mc.getOverlay() == null && contents != null && !loaded(textures, read.id())) {
                  boolean large = (long)contents.getWidth() * contents.getHeight() >= 262144L;
                  if (large && sent > 0) {
                     READ.add(read);
                     ASKED.add(read.id());
                     contents = null;
                     break;
                  }

                  applied = true;
                  var image=contents; com.mojang.blaze3d.platform.TextureUtil.prepareImage(read.texture().getId(),image.getWidth(),image.getHeight()); RenderSystem.bindTexture(read.texture().getId());image.upload(0,0,0,0,0,image.getWidth(),image.getHeight(),false,false,false,true);
                  textures.register(read.id(), read.texture());
                  sent += large ? 4 : 1;
               }
            } catch (Throwable failure) {
               try {
                  read.texture().close();
               } catch (Throwable var12) {
               }

               giveUp(failure);
            } finally {
               if (!applied && contents != null) {
                  contents.close();
               }
            }
         }
      }
   }

   private static boolean loaded(TextureManager textures, ResourceLocation id) {
      return ((TextureManagerAccessor)textures).cubeonclient$byPath().containsKey(id);
   }

   public static boolean loaded(ResourceLocation id) {
      try {
         return id != null && loaded(Minecraft.getInstance().getTextureManager(), id);
      } catch (Throwable unknown) {
         return false;
      }
   }

   public static void cancel(ResourceLocation id) {
      if (id != null && ASKED.contains(id)) {
         CANCELLED.add(id);
      }
   }

   private static ExecutorService worker() {
      if (worker == null) {
         worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "CubeOnClient-Pictures");
            thread.setDaemon(true);
            thread.setPriority(1);
            return thread;
         });
      }

      return worker;
   }

   private static void giveUp(Throwable failure) {
      if (!broken) {
         broken = true;
         LoggerFactory.getLogger("CubeOnClient").warn("Menu pictures are no longer read ahead", failure);

         PicturesAhead.Read left;
         while ((left = READ.poll()) != null) {
            if (left.contents() != null) {
               left.contents().close();
            }
         }

         ASKED.clear();
         CANCELLED.clear();
      }
   }

   private record Read(ResourceLocation id, SimpleTexture texture, com.mojang.blaze3d.platform.NativeImage contents) {
   }
}
