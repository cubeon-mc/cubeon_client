package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import java.nio.LongBuffer;
import net.cubeonclient.hud.performance.ExperimentalVulkanPipelines;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo.Buffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanRenderPipeline.class)
public abstract class ExperimentalVulkanPipelineUseMixin {
   @WrapOperation(
      method = "compile",
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/vulkan/VK12;vkCreateGraphicsPipelines(Lorg/lwjgl/vulkan/VkDevice;JLorg/lwjgl/vulkan/VkGraphicsPipelineCreateInfo$Buffer;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Ljava/nio/LongBuffer;)I"
      ),
      require = 2,
      allow = 2
   )
   private static int cubeonclient$reusePipelineData(
      VkDevice vkDevice,
      long existing,
      Buffer infos,
      VkAllocationCallbacks allocator,
      LongBuffer output,
      Operation<Integer> original,
      @Local(argsOnly = true) VulkanDevice device
   ) {
      ExperimentalVulkanPipelines.Cache cache = ((ExperimentalVulkanPipelines)device).cubeonclient$pipelineCache();
      return cache == null
         ? (Integer)original.call(new Object[]{vkDevice, existing, infos, allocator, output})
         : cache.compile(vkDevice, existing, infos, allocator, output, original);
   }
}
