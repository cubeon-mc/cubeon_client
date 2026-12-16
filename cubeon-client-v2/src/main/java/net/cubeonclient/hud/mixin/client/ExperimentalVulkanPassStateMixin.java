package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanRenderPass.class)
public abstract class ExperimentalVulkanPassStateMixin {
   @Unique
   private boolean cubeonclient$scissorSet;
   @Unique
   private int cubeonclient$x;
   @Unique
   private int cubeonclient$y;
   @Unique
   private int cubeonclient$width;
   @Unique
   private int cubeonclient$height;
   @Unique
   private byte[] cubeonclient$constants;
   @Unique
   private int cubeonclient$constantSize;
   @Unique
   private int cubeonclient$constantOffset;
   @Unique
   private int cubeonclient$stages;
   @Unique
   private long cubeonclient$constantLayout;

   @WrapOperation(
      method = "enableScissor",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanRenderPass;setScissor(Lorg/lwjgl/system/MemoryStack;Lorg/lwjgl/vulkan/VkCommandBuffer;IIII)V"
      ),
      require = 1,
      allow = 1
   )
   private void cubeonclient$changedScissor(MemoryStack stack, VkCommandBuffer buffer, int x, int y, int width, int height, Operation<Void> original) {
      if (!RenderSystem.isOnRenderThread() || !this.getClass().equals(VulkanRenderPass.class)) {
         this.cubeonclient$scissorSet = false;
         original.call(new Object[]{stack, buffer, x, y, width, height});
      } else if (!this.cubeonclient$scissorSet
         || x != this.cubeonclient$x
         || y != this.cubeonclient$y
         || width != this.cubeonclient$width
         || height != this.cubeonclient$height) {
         original.call(new Object[]{stack, buffer, x, y, width, height});
         this.cubeonclient$scissorSet = true;
         this.cubeonclient$x = x;
         this.cubeonclient$y = y;
         this.cubeonclient$width = width;
         this.cubeonclient$height = height;
      }
   }

   @Inject(method = "setPipeline", at = @At("HEAD"))
   private void cubeonclient$invalidateConstants(CallbackInfo ci) {
      this.cubeonclient$constantSize = 0;
   }

   @WrapOperation(
      method = "pushConstants",
      at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdPushConstants(Lorg/lwjgl/vulkan/VkCommandBuffer;JIILjava/nio/ByteBuffer;)V")
   )
   private void cubeonclient$changedConstants(VkCommandBuffer buffer, long layout, int stages, int offset, ByteBuffer values, Operation<Void> original) {
      int size = values.remaining();
      int position = values.position();
      if (RenderSystem.isOnRenderThread()
         && this.getClass().equals(VulkanRenderPass.class)
         && values.isDirect()
         && size != 0
         && size <= 256
         && size % 4 == 0
         && offset >= 0
         && offset % 4 == 0) {
         boolean identical = this.cubeonclient$constantSize == size
            && this.cubeonclient$constantLayout == layout
            && this.cubeonclient$stages == stages
            && this.cubeonclient$constantOffset == offset;

         for (int i = 0; identical && i < size; i++) {
            identical = this.cubeonclient$constants[i] == values.get(position + i);
         }

         if (!identical) {
            original.call(new Object[]{buffer, layout, stages, offset, values});
            if (this.cubeonclient$constants == null) {
               this.cubeonclient$constants = new byte[256];
            }

            for (int i = 0; i < size; i++) {
               this.cubeonclient$constants[i] = values.get(position + i);
            }

            this.cubeonclient$constantSize = size;
            this.cubeonclient$constantLayout = layout;
            this.cubeonclient$stages = stages;
            this.cubeonclient$constantOffset = offset;
         }
      } else {
         this.cubeonclient$constantSize = 0;
         original.call(new Object[]{buffer, layout, stages, offset, values});
      }
   }
}
