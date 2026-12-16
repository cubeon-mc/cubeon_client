package net.cubeonclient.hud.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LiveView {
   public static final ResourceLocation PICTURE = new ResourceLocation("cubeon-client", "live_view");
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Preview");
   private static final int IDLE_FRAMES = 4;
   private static final long STALLED_NANOS = 1500000000L;
   private static LiveView.Copy copy;
   private static boolean asked;
   private static boolean filled;
   private static int idle;
   private static boolean failed;
   private static long requests;
   private static long waitingSince;
   private static boolean stalled;

   private LiveView() {
   }

   public static boolean request() {
      if (failed) {
         return false;
      }

      try {
         requests++;
         Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         if (mc.level == null) {
            return false;
         }

         RenderTarget source = source(mc);
         if (source == null) {
            return false;
         }

         if (asked) {
            long now = System.nanoTime();
            if (waitingSince == 0L) {
               waitingSince = now;
            } else if (now - waitingSince > 1500000000L) {
               stalled = true;
            }
         } else {
            waitingSince = 0L;
            stalled = false;
         }

         if (copy == null) {
            LiveView.Copy fresh = new LiveView.Copy();
            mc.getTextureManager().register(PICTURE, fresh);
            copy = fresh;
         }

         if (!copy.fits(source)) {
            copy.make(source);
            filled = false;
         }

         asked = true;
         idle = 0;
         return filled;
      } catch (RuntimeException failure) {
         giveUp(failure);
         return false;
      }
   }

   public static boolean unavailable() {
      return failed || stalled;
   }

   public static void release() {
      waitingSince = 0L;
      stalled = false;
      if (copy != null) {
         long asOf = requests;

         try {
            net.minecraft.client.Minecraft.getInstance().execute(() -> {
               try {
                  if (copy != null && copy.made() && requests == asOf) {
                     copy.drop();
                     filled = false;
                     asked = false;
                     idle = 0;
                  }
               } catch (RuntimeException failure) {
                  giveUp(failure);
               }
            });
         } catch (RuntimeException var3) {
         }
      }
   }

   public static void capture() {
      if (!failed && copy != null) {
         try {
            if (!asked) {
               if (copy.made() && ++idle >= 4) {
                  copy.drop();
                  filled = false;
               }

               return;
            }

            asked = false;
            RenderTarget source = source(net.minecraft.client.Minecraft.getInstance());
            if (source == null || !copy.fits(source)) {
               return;
            }

            int oldRead=org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER_BINDING);
            org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,source.frameBufferId);
            RenderSystem.bindTexture(copy.getId());
            org.lwjgl.opengl.GL11.glCopyTexSubImage2D(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,0,0,0,0,source.width,source.height);
            org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,oldRead);
            filled = true;
         } catch (RuntimeException failure) {
            giveUp(failure);
         }
      }
   }

   private static RenderTarget source(Minecraft mc) {
      RenderTarget main=mc.getMainRenderTarget();
      return main!=null && main.width>0 && main.height>0 ? main : null;
   }

   private static void giveUp(RuntimeException failure) {
      failed = true;
      filled = false;
      asked = false;
      LOGGER.warn("The settings preview cannot show the game until the game is restarted", failure);
   }

   private static final class Copy extends AbstractTexture {
      int width,height;
      public void load(net.minecraft.server.packs.resources.ResourceManager resources) { }
      boolean made(){return width>0 && height>0;}
      boolean fits(RenderTarget source){return made() && width==source.width && height==source.height;}
      void make(RenderTarget source){
         drop();width=source.width;height=source.height;
         com.mojang.blaze3d.platform.TextureUtil.prepareImage(getId(),width,height);
         setFilter(true,false);
      }
      void drop(){releaseId();width=height=0;}
   }
}
