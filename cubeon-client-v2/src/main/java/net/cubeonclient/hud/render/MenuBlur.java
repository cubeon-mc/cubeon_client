package net.cubeonclient.hud.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice.MappedView;
import java.util.List;
import java.util.Map;
import net.cubeonclient.hud.mixin.client.PostChainAccessor;
import net.cubeonclient.hud.mixin.client.PostPassAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;

public final class MenuBlur {
   public static final Identifier RECIPE = Identifier.fromNamespaceAndPath("cubeon-client", "menu_blur");
   private static final String BLOCK = "BlurConfig";
   private static final int BLOCK_BYTES = 16;
   private static PostChain tuned;
   private static GpuBuffer[] blocks;
   private static float written = -1.0F;
   private static PostChain warmed;
   private static boolean warmFailed;

   private MenuBlur() {
   }

   public static boolean tune(PostChain chain, float share) {
      List<PostPass> passes = ((PostChainAccessor)chain).getPasses();
      if (passes.isEmpty()) {
         return false;
      }

      if (chain != tuned) {
         for (PostPass pass : passes) {
            if (!((PostPassAccessor)pass).getCustomUniforms().containsKey("BlurConfig")) {
               return false;
            }
         }

         GpuBuffer[] fresh = new GpuBuffer[passes.size()];

         for (int i = 0; i < fresh.length; i++) {
            fresh[i] = RenderSystem.getDevice().createBuffer(() -> "cubeon-client:MenuBlurConfig", 130, 16L);
            Map<String, GpuBuffer> uniforms = ((PostPassAccessor)passes.get(i)).getCustomUniforms();
            GpuBuffer old = uniforms.put("BlurConfig", fresh[i]);
            if (old != null && old != fresh[i]) {
               old.close();
            }
         }

         blocks = fresh;
         tuned = chain;
         written = -1.0F;
      }

      float strength = Math.max(0.0F, Math.min(1.0F, share));
      if (strength != written) {
         for (int i = 0; i < blocks.length; i++) {
            boolean across = (i & 1) == 0;
            MappedView view = blocks[i].map(false, true);

            try {
               Std140Builder builder = Std140Builder.intoBuffer(view.data());
               builder.putVec2(across ? 1.0F : 0.0F, across ? 0.0F : 1.0F);
               builder.putFloat(strength);
            } catch (Throwable var10) {
               if (view != null) {
                  try {
                     view.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (view != null) {
               view.close();
            }
         }

         written = strength;
      }

      return true;
   }

   public static void warm() {
      if (!warmFailed) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.isGameLoadFinished()) {
            try {
               PostChain chain = mc.getShaderManager().getPostChain(RECIPE, LevelTargetBundle.MAIN_TARGETS);
               if (chain == null || chain == warmed) {
                  return;
               }

               warmed = chain;

               for (PostPass pass : ((PostChainAccessor)chain).getPasses()) {
                  RenderSystem.getCompiledPipeline(((PostPassAccessor)pass).getPipeline());
               }
            } catch (RuntimeException failure) {
               warmFailed = true;
            }
         }
      }
   }
}
