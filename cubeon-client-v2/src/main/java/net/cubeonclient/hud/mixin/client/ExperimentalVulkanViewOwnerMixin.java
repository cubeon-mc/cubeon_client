package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer.Direct;
import net.cubeonclient.hud.performance.ExperimentalVulkanViews;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Direct.class)
public abstract class ExperimentalVulkanViewOwnerMixin implements ExperimentalVulkanViews {
   @Shadow
   @Final
   protected VulkanDevice device;
   @Unique
   private ExperimentalVulkanViews.Cache cubeonclient$views;

   @Override
   public ExperimentalVulkanViews.Cache cubeonclient$views() {
      if (this.cubeonclient$views == null) {
         this.cubeonclient$views = new ExperimentalVulkanViews.Cache();
      }

      return this.cubeonclient$views;
   }

   @Inject(method = "destroy", at = @At("HEAD"))
   private void cubeonclient$destroyViews(CallbackInfo ci) {
      if (this.cubeonclient$views != null) {
         this.cubeonclient$views.destroy(this.device.vkDevice());
         this.cubeonclient$views = null;
      }
   }
}
