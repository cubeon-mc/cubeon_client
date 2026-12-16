package com.cubeon.client.hud.blur;

import com.cubeon.client.hud.CameraBlur;
import com.cubeon.client.hud.CubeonHudConfig;
import net.cubeonclient.hud.mixin.client.PostChainAccessor;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CameraBlurRenderer {
   private static PostChain effect;
   private static Object resources;
   private static int width;
   private static int height;
   private static final Logger LOG = LoggerFactory.getLogger("CubeonCameraBlur");
   private static Object scene;
   private static boolean failed;
   private static volatile boolean resetRequested;
   public static double fov = 70.0;

   public static void beginFrame() {
      Minecraft client = Minecraft.getInstance();
      if (resetRequested || !(net.cubeonclient.hud.modules.impl.render.MotionBlurModule.activeStrength()>0) || client.level == null || client.screen != null || client.level != scene) {
         shutdown();
         scene = client.level;
      }
   }

   public static void reset() {
      resetRequested = true;
   }

   public static void shutdown() {
      resetRequested = false;
      CameraBlur.INSTANCE.reset();
      release();
      failed = false;
      scene = null;
   }

   public static void render(GameRenderer renderer) {
      Minecraft client = Minecraft.getInstance();
      if (!failed && net.cubeonclient.hud.modules.impl.render.MotionBlurModule.activeStrength()>0 && client.level != null && client.screen == null) {
         RenderTarget main = client.getMainRenderTarget();
         if (main.width > 0 && main.height > 0) {
            Camera camera = renderer.getMainCamera();
            CameraBlur blur = CameraBlur.INSTANCE;
            blur.update(
               System.nanoTime(),
               camera.getYRot(),
               camera.getXRot(),
               fov,
               (double)main.width / main.height,
               client.level,
               true,
               net.cubeonclient.hud.modules.impl.render.MotionBlurModule.activeStrength()
            );
            if (blur.moving()) {
               try {
                  if (resources != client.getResourceManager() || width != main.width || height != main.height) {
                     release();
                  }

                  if (effect == null) {
                     effect = new PostChain(
                        client.getTextureManager(), client.getResourceManager(), main, ResourceLocation.tryParse("cubeon-client:shaders/post/camera_blur.json")
                     );
                     effect.resize(main.width, main.height);
                     resources = client.getResourceManager();
                     width = main.width;
                     height = main.height;
                  }

                  List<PostPass> passes = ((PostChainAccessor)effect).getPasses();
                  Uniform vector = passes.get(0).getEffect().getUniform("BlurVector");
                  if (vector == null) {
                     throw new IllegalStateException("Camera blur uniform is unavailable");
                  }

                  vector.set(blur.x(), blur.y());
                  effect.process(0.0F);
               } catch (Exception | LinkageError error) {
                  release();
                  failed = true;
                  blur.reset();
                  LOG.warn("Camera blur disabled for this session; renderer could not apply the optional effect", error);
               } finally {
                  main.bindWrite(true);
               }
            }
         }
      }
   }

   private static void release() {
      if (effect != null) {
         try {
            effect.close();
         } catch (Exception | LinkageError var1) {
         }
      }

      effect = null;
      resources = null;
      height = 0;
      width = 0;
   }
}
