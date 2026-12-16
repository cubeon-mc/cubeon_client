package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.vulkan.Destroyable;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.DestructionQueue.Destroyer;
import net.cubeonclient.hud.performance.ExperimentalVulkanDestroyer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(VulkanCommandEncoder.class)
public abstract class ExperimentalVulkanDestroyMixin {
   @Unique
   private ExperimentalVulkanDestroyer cubeonclient$destroyer;

   @ModifyArg(
      method = "<init>",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/renderpearl/backend/vulkan/DestructionQueue;<init>(ILcom/mojang/renderpearl/backend/vulkan/DestructionQueue$Destroyer;)V"
      ),
      index = 1
   )
   private Destroyer<Destroyable> cubeonclient$cleanupWorker(Destroyer<Destroyable> original) {
      this.cubeonclient$destroyer = new ExperimentalVulkanDestroyer(original);
      return this.cubeonclient$destroyer;
   }

   @WrapMethod(method = "destroy")
   private void cubeonclient$finishCleanup(Operation<Void> original) {
      try {
         original.call(new Object[0]);
      } finally {
         if (this.cubeonclient$destroyer != null) {
            this.cubeonclient$destroyer.finish();
         }
      }
   }
}
