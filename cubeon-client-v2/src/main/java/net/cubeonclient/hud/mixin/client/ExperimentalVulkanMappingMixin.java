package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer.Direct;
import net.cubeonclient.hud.performance.ExperimentalVulkanMapping;
import org.lwjgl.PointerBuffer;
import org.lwjgl.util.vma.Vma;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Direct.class)
public abstract class ExperimentalVulkanMappingMixin implements ExperimentalVulkanMapping {
   @Shadow
   @Final
   protected VulkanDevice device;
   @Shadow
   @Final
   private long vmaAllocation;
   @Shadow
   private int mappingRefCount;
   @Unique
   private volatile long cubeonclient$pointer;

   @Override
   public boolean cubeonclient$mappingRetained() {
      return this.cubeonclient$pointer != 0L;
   }

   @WrapOperation(method = "map", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/vma/Vma;vmaMapMemory(JJLorg/lwjgl/PointerBuffer;)I"))
   private int cubeonclient$retainMapping(long allocator, long allocation, PointerBuffer output, Operation<Integer> original) {
      long pointer = this.cubeonclient$pointer;
      if (pointer != 0L) {
         output.put(0, pointer);
         return 0;
      }

      int result = (Integer)original.call(new Object[]{allocator, allocation, output});
      if (result == 0 && this.mappingRefCount == 1) {
         this.cubeonclient$pointer = output.get(0);
      }

      return result;
   }

   @Inject(method = "destroy", at = @At("HEAD"))
   private void cubeonclient$releaseMapping(CallbackInfo ci) {
      if (this.cubeonclient$pointer != 0L) {
         this.cubeonclient$pointer = 0L;
         Vma.vmaUnmapMemory(this.device.vma(), this.vmaAllocation);
      }
   }
}
