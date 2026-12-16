package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import java.nio.LongBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(VulkanCommandEncoder.class)
public abstract class ExperimentalVulkanSemaphoreMixin {
   @Shadow
   @Final
   private VulkanDevice device;
   @Shadow
   @Final
   private long submitSemaphore;
   @Shadow
   private long currentSubmitIndex;
   @Shadow
   private long completedSubmitIndex;

   @WrapMethod(method = "awaitSubmitCompletion(JJ)Z")
   private boolean cubeonclient$pollCounter(long index, long timeout, Operation<Boolean> original) {
      if (timeout == 0L && RenderSystem.isOnRenderThread() && index > this.completedSubmitIndex && index < this.currentSubmitIndex) {
         MemoryStack stack = MemoryStack.stackPush();

         boolean var10;
         try {
            LongBuffer value = stack.mallocLong(1);
            int result = VK12.vkGetSemaphoreCounterValue(this.device.vkDevice(), this.submitSemaphore, value);
            VulkanUtils.crashIfFailure(this.device, result, "FastPulse: failed to read submit semaphore");
            boolean complete = value.get(0) >= index;
            if (complete) {
               this.completedSubmitIndex = index;
            }

            var10 = complete;
         } catch (Throwable var12) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (stack != null) {
            stack.close();
         }

         return var10;
      } else {
         return (Boolean)original.call(new Object[]{index, timeout});
      }
   }
}
