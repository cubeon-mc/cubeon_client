package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import net.cubeonclient.hud.performance.ExperimentalVulkanPipelines;
import org.lwjgl.vulkan.VkDevice;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanDevice.class)
public abstract class ExperimentalVulkanPipelineOwnerMixin implements ExperimentalVulkanPipelines {
   @Shadow
   @Final
   private VkDevice vkDevice;
   @Unique
   private ExperimentalVulkanPipelines.Cache cubeonclient$cache;

   @Override
   public ExperimentalVulkanPipelines.Cache cubeonclient$pipelineCache() {
      return this.cubeonclient$cache;
   }

   @Inject(method = "<init>", at = @At("RETURN"))
   private void cubeonclient$createCache(CallbackInfo ci) {
      this.cubeonclient$cache = new ExperimentalVulkanPipelines.Cache();
      this.cubeonclient$cache.create(this.vkDevice);
   }

   @Inject(
      method = "close",
      at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkDestroyDevice(Lorg/lwjgl/vulkan/VkDevice;Lorg/lwjgl/vulkan/VkAllocationCallbacks;)V")
   )
   private void cubeonclient$destroyCache(CallbackInfo ci) {
      if (this.cubeonclient$cache != null) {
         this.cubeonclient$cache.destroy(this.vkDevice);
      }
   }
}
