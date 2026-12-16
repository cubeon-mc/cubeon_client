package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer.Direct;
import net.cubeonclient.hud.performance.ExperimentalVulkanMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer$Direct$1")
public abstract class ExperimentalVulkanUnmapMixin {
   @Shadow
   @Final
   Direct this$0;

   @WrapWithCondition(method = "run", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/vma/Vma;vmaUnmapMemory(JJ)V"))
   private boolean cubeonclient$releaseOnlyUnretained(long allocator, long allocation) {
      return !((ExperimentalVulkanMapping)this.this$0).cubeonclient$mappingRetained();
   }
}
