package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.vulkan.Destroyable;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer.Direct;
import java.nio.LongBuffer;
import net.cubeonclient.hud.performance.ExperimentalVulkanViews;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkBufferViewCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanRenderPass.class)
public abstract class ExperimentalVulkanTexelViewsMixin {
   @Unique
   private boolean cubeonclient$retainedView;

   @WrapOperation(
      method = "pushDescriptors",
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/vulkan/VK12;vkCreateBufferView(Lorg/lwjgl/vulkan/VkDevice;Lorg/lwjgl/vulkan/VkBufferViewCreateInfo;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Ljava/nio/LongBuffer;)I"
      )
   )
   private int cubeonclient$reuseView(
      VkDevice device,
      VkBufferViewCreateInfo info,
      VkAllocationCallbacks allocator,
      LongBuffer output,
      Operation<Integer> original,
      @Local GpuBufferSlice slice
   ) {
      this.cubeonclient$retainedView = false;
      if (RenderSystem.isOnRenderThread() && allocator == null && info.pNext() == 0L && slice.buffer() instanceof Direct direct && !direct.isClosed()) {
         ExperimentalVulkanViews.Cache cache = ((ExperimentalVulkanViews)direct).cubeonclient$views();
         ExperimentalVulkanViews.Key key = ExperimentalVulkanViews.Key.of(info);
         long handle = cache.find(key);
         if (handle != 0L) {
            output.put(output.position(), handle);
            this.cubeonclient$retainedView = true;
            return 0;
         }

         int result = (Integer)original.call(new Object[]{device, info, allocator, output});
         if (result == 0) {
            this.cubeonclient$retainedView = cache.retain(key, output.get(output.position()));
         }

         return result;
      } else {
         return (Integer)original.call(new Object[]{device, info, allocator, output});
      }
   }

   @WrapWithCondition(
      method = "pushDescriptors",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;queueForDestroy(Lcom/mojang/renderpearl/backend/vulkan/Destroyable;)V"
      )
   )
   private boolean cubeonclient$keepOwnedView(VulkanCommandEncoder encoder, Destroyable destroyable) {
      boolean retained = this.cubeonclient$retainedView;
      this.cubeonclient$retainedView = false;
      return !retained;
   }
}
