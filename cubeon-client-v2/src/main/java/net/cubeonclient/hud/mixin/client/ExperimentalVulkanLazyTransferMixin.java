package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanTransientMemory;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue.Submission;
import net.cubeonclient.hud.performance.ExperimentalVulkanTransferOrder;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanTransientMemory.class)
public abstract class ExperimentalVulkanLazyTransferMixin {
   @Shadow
   @Final
   private VulkanDevice device;
   @Shadow
   @Final
   private VulkanCommandEncoder encoder;
   @Shadow
   private VkCommandBuffer commandBuffer;

   @WrapOperation(
      method = "beginSubmit",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;allocateAndBeginTransientCommandBuffer()Lorg/lwjgl/vulkan/VkCommandBuffer;"
      )
   )
   private VkCommandBuffer cubeonclient$allocateWhenNeeded(VulkanCommandEncoder owner, Operation<VkCommandBuffer> original) {
      if (this.commandBuffer != null) {
         throw new IllegalStateException("FastPulse: previous transient recording is still open");
      } else {
         return !VulkanTransientMemory.class.desiredAssertionStatus() && this.getClass().equals(VulkanTransientMemory.class)
            ? null
            : (VkCommandBuffer)original.call(new Object[]{owner});
      }
   }

   @WrapWithCondition(
      method = "beginSubmit",
      at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;execute(Lorg/lwjgl/vulkan/VkCommandBuffer;)V")
   )
   private boolean cubeonclient$queueExistingBuffer(VulkanCommandEncoder owner, VkCommandBuffer command) {
      return command != null;
   }

   @Inject(
      method = "recordGpuMappedCopy",
      at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkBufferCopy;calloc(ILorg/lwjgl/system/MemoryStack;)Lorg/lwjgl/vulkan/VkBufferCopy$Buffer;")
   )
   private void cubeonclient$startTransferRecording(CallbackInfo ci) {
      if (this.commandBuffer == null) {
         this.commandBuffer = this.encoder.allocateAndBeginTransientCommandBuffer();
         Submission submission = ((ExperimentalVulkanTransferEncoderAccessor)this.encoder).cubeonclient$submission();
         ((ExperimentalVulkanTransferOrder)submission).cubeonclient$prependTransfer(this.commandBuffer, this.device.graphicsQueue());
      }
   }

   @WrapOperation(method = "endSubmit", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkEndCommandBuffer(Lorg/lwjgl/vulkan/VkCommandBuffer;)I"))
   private int cubeonclient$endExistingBuffer(VkCommandBuffer command, Operation<Integer> original) {
      return command == null ? 0 : (Integer)original.call(new Object[]{command});
   }
}
