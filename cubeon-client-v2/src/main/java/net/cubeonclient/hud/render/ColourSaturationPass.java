package net.cubeonclient.hud.render;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice.MappedView;
import java.util.List;
import java.util.Map;
import net.cubeonclient.hud.mixin.client.PostChainAccessor;
import net.cubeonclient.hud.mixin.client.PostPassAccessor;
import net.cubeonclient.hud.modules.impl.render.ColourSaturationModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ColourSaturationPass {
   private static boolean irisChecked;
   private static Method irisInstance;
   private static Method irisPackInUse;
   private static boolean shaderPackActive;
   private static long shaderPackCheckedAt;
   public static final Identifier RECIPE = Identifier.fromNamespaceAndPath("cubeon-client", "colour_saturation");
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Saturation");
   private static final String BLOCK = "SaturationConfig";
   private static final int BLOCK_BYTES = 16;
   private static PostChain tuned;
   private static GpuBuffer block;
   private static float written = Float.NaN;
   private static boolean failed;

   private ColourSaturationPass() {
   }

   public static void retry() {
      failed = false;
   }

   public static void apply(GraphicsResourceAllocator allocator) {
      if (!failed && allocator != null) {
         float amount = ColourSaturationModule.amount();
         if (!(Math.abs(amount - 1.0F) < 0.005F)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !isShaderPackActive()) {
               try {
                  PostChain chain = mc.getShaderManager().getPostChain(RECIPE, LevelTargetBundle.MAIN_TARGETS);
                  if (chain == null) {
                     giveUp("the game could not build the effect", null);
                     return;
                  }

                  if (!tune(chain, amount)) {
                     giveUp("the effect has no place for the amount", null);
                     return;
                  }

                  chain.process(mc.gameRenderer.mainRenderTarget(), allocator);
               } catch (RuntimeException failure) {
                  giveUp("the effect could not be run", failure);
               }
            }
         }
      }
   }

   private static boolean tune(PostChain chain, float amount) {
      if (chain != tuned) {
         List<PostPass> passes = ((PostChainAccessor)chain).getPasses();
         if (passes.isEmpty()) {
            return false;
         }

         Map<String, GpuBuffer> uniforms = ((PostPassAccessor)passes.getFirst()).getCustomUniforms();
         if (!uniforms.containsKey("SaturationConfig")) {
            return false;
         }

         GpuBuffer fresh = RenderSystem.getDevice().createBuffer(() -> "cubeon-client:SaturationConfig", 130, 16L);
         GpuBuffer old = uniforms.put("SaturationConfig", fresh);
         if (old != null && old != fresh) {
            old.close();
         }

         block = fresh;
         tuned = chain;
         written = Float.NaN;
      }

      if (amount != written) {
         MappedView view = block.map(false, true);

         try {
            Std140Builder.intoBuffer(view.data()).putFloat(amount);
         } catch (Throwable var7) {
            if (view != null) {
               try {
                  view.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (view != null) {
            view.close();
         }

         written = amount;
      }

      return true;
   }

   private static void giveUp(String why, RuntimeException failure) {
      failed = true;
      tuned = null;
      block = null;
      if (failure == null) {
         LOGGER.warn("Colour Saturation is off until it is switched off and on again: {}", why);
      } else {
         LOGGER.warn("Colour Saturation is off until it is switched off and on again: {}", why, failure);
      }
   }
   public static boolean isShaderPackActive() {
      long now = System.nanoTime();
      if (irisChecked && now - shaderPackCheckedAt < 500000000L) {
         return shaderPackActive;
      }

      shaderPackCheckedAt = now;
      if (!irisChecked) {
         irisChecked = true;
         if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
               Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               irisInstance = api.getMethod("getInstance");
               irisPackInUse = api.getMethod("isShaderPackInUse");
            } catch (Throwable t) {
               irisInstance = null;
               irisPackInUse = null;
               shaderPackActive = true;
               return true;
            }
         }
      }

      if (irisInstance != null && irisPackInUse != null) {
         try {
            shaderPackActive = Boolean.TRUE.equals(irisPackInUse.invoke(irisInstance.invoke(null)));
         } catch (Throwable t) {
            shaderPackActive = true;
         }

         return shaderPackActive;
      } else {
         return shaderPackActive;
      }
   }
}
