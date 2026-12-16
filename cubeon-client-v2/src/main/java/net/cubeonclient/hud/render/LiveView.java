package net.cubeonclient.hud.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LiveView {
   public static final Identifier PICTURE = Identifier.fromNamespaceAndPath("cubeon-client", "live_view");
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
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            return false;
         }

         GpuTexture source = source(mc);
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
            Minecraft.getInstance().schedule(() -> {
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
            GpuTexture source = source(Minecraft.getInstance());
            if (source == null || !copy.fits(source)) {
               return;
            }

            RenderSystem.getDevice()
               .createCommandEncoder()
               .copyTextureToTexture(source, copy.getTexture(), 0, 0, 0, 0, 0, source.getWidth(0), source.getHeight(0));
            filled = true;
         } catch (RuntimeException failure) {
            giveUp(failure);
         }
      }
   }

   private static GpuTexture source(Minecraft mc) {
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      GpuTexture color = main == null ? null : main.getColorTexture();
      if (color != null && !color.isClosed() && color.getWidth(0) > 0 && color.getHeight(0) > 0) {
         return (color.usage() & 2) != 0 && color.getDepthOrLayers() <= 1 ? color : null;
      } else {
         return null;
      }
   }

   private static void giveUp(RuntimeException failure) {
      failed = true;
      filled = false;
      asked = false;
      LOGGER.warn("The settings preview cannot show the game until the game is restarted", failure);
   }

   private static final class Copy extends AbstractTexture {
      private int width;
      private int height;
      private GpuFormat format;

      boolean made() {
         return this.texture != null;
      }

      boolean fits(GpuTexture source) {
         return this.texture != null
            && !this.texture.isClosed()
            && this.width == source.getWidth(0)
            && this.height == source.getHeight(0)
            && this.format == source.getFormat();
      }

      void make(GpuTexture source) {
         this.drop();
         GpuDevice device = RenderSystem.getDevice();
         int w = source.getWidth(0);
         int h = source.getHeight(0);
         GpuFormat kind = source.getFormat();
         this.texture = device.createTexture(() -> "CubeOnClient settings preview", 15, kind, w, h, 1, 1);
         this.textureView = device.createTextureView(this.texture);
         this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         this.width = w;
         this.height = h;
         this.format = kind;
      }

      void drop() {
         this.releaseTextures();
         this.width = 0;
         this.height = 0;
         this.format = null;
      }
   }
}
