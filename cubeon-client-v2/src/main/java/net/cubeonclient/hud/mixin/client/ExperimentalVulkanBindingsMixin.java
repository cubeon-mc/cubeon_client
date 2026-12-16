package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import java.nio.LongBuffer;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanRenderPass.class)
public abstract class ExperimentalVulkanBindingsMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.vulkanBindings")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod");
   @Shadow
   @Final
   protected ReferenceList<Object> uniforms;
   @Unique
   private long cubeonclient$pipeline;
   @Unique
   private long cubeonclient$vertex;
   @Unique
   private long cubeonclient$vertexOffset;
   @Unique
   private long cubeonclient$index;
   @Unique
   private long cubeonclient$indexOffset;
   @Unique
   private int cubeonclient$indexType;
   @Unique
   private boolean cubeonclient$pipelineSet;
   @Unique
   private boolean cubeonclient$vertexSet;
   @Unique
   private boolean cubeonclient$indexSet;

   @Unique
   private boolean cubeonclient$eligible() {
      return cubeonclient$enabled && RenderSystem.isOnRenderThread() && this.getClass().equals(VulkanRenderPass.class);
   }

   @WrapWithCondition(
      method = "setPipeline",
      at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindPipeline(Lorg/lwjgl/vulkan/VkCommandBuffer;IJ)V")
   )
   private boolean cubeonclient$bindPipeline(VkCommandBuffer buffer, int point, long pipeline) {
      if (!this.cubeonclient$eligible()) {
         this.cubeonclient$pipelineSet = false;
         return true;
      } else {
         boolean changed = !this.cubeonclient$pipelineSet || pipeline != this.cubeonclient$pipeline;
         this.cubeonclient$pipelineSet = true;
         this.cubeonclient$pipeline = pipeline;
         return changed;
      }
   }

   @WrapWithCondition(
      method = "setVertexBuffer",
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindVertexBuffers(Lorg/lwjgl/vulkan/VkCommandBuffer;ILjava/nio/LongBuffer;Ljava/nio/LongBuffer;)V"
      )
   )
   private boolean cubeonclient$bindVertices(VkCommandBuffer command, int first, LongBuffer buffers, LongBuffer offsets) {
      if (this.cubeonclient$eligible() && first == 0 && buffers.remaining() == 1 && offsets.remaining() == 1) {
         long buffer = buffers.get(buffers.position());
         long offset = offsets.get(offsets.position());
         boolean changed = !this.cubeonclient$vertexSet || buffer != this.cubeonclient$vertex || offset != this.cubeonclient$vertexOffset;
         this.cubeonclient$vertexSet = true;
         this.cubeonclient$vertex = buffer;
         this.cubeonclient$vertexOffset = offset;
         return changed;
      } else {
         this.cubeonclient$vertexSet = false;
         return true;
      }
   }

   @WrapWithCondition(
      method = "setIndexBuffer",
      at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindIndexBuffer(Lorg/lwjgl/vulkan/VkCommandBuffer;JJI)V")
   )
   private boolean cubeonclient$bindIndices(VkCommandBuffer command, long buffer, long offset, int type) {
      if (!this.cubeonclient$eligible()) {
         this.cubeonclient$indexSet = false;
         return true;
      } else {
         boolean changed = !this.cubeonclient$indexSet
            || buffer != this.cubeonclient$index
            || offset != this.cubeonclient$indexOffset
            || type != this.cubeonclient$indexType;
         this.cubeonclient$indexSet = true;
         this.cubeonclient$index = buffer;
         this.cubeonclient$indexOffset = offset;
         this.cubeonclient$indexType = type;
         return changed;
      }
   }

   @WrapMethod(method = "setUniform")
   private void cubeonclient$unchangedUniform(int slot, Object value, Operation<Void> original) {
      if (!this.cubeonclient$eligible() || value == null || slot < 0 || slot >= this.uniforms.size() || this.uniforms.get(slot) != value) {
         original.call(new Object[]{slot, value});
      }
   }
}
