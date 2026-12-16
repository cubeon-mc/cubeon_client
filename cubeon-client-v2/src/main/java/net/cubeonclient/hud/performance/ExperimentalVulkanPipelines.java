package net.cubeonclient.hud.performance;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.nio.LongBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPipelineCacheCreateInfo;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo.Buffer;
import org.slf4j.LoggerFactory;

public interface ExperimentalVulkanPipelines {
   ExperimentalVulkanPipelines.Cache cubeonclient$pipelineCache();

   final class Cache {
      private long handle;

      public synchronized void create(VkDevice device) {
         MemoryStack stack = MemoryStack.stackPush();

         try {
            LongBuffer result = stack.mallocLong(1);
            int status = VK12.vkCreatePipelineCache(device, VkPipelineCacheCreateInfo.calloc(stack).sType$Default(), null, result);
            if (status == 0) {
               this.handle = result.get(0);
            } else {
               LoggerFactory.getLogger("cubeonclient/experimental")
                  .warn("Vulkan pipeline cache unavailable ({}); retaining uncached pipeline compilation", status);
            }
         } catch (Throwable var6) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (stack != null) {
            stack.close();
         }
      }

      public synchronized int compile(
         VkDevice device, long existing, Buffer infos, VkAllocationCallbacks allocator, LongBuffer output, Operation<Integer> original
      ) {
         return (Integer)original.call(new Object[]{device, existing != 0L ? existing : this.handle, infos, allocator, output});
      }

      public synchronized void destroy(VkDevice device) {
         if (this.handle != 0L) {
            VK12.vkDestroyPipelineCache(device, this.handle, null);
            this.handle = 0L;
         }
      }
   }
}
