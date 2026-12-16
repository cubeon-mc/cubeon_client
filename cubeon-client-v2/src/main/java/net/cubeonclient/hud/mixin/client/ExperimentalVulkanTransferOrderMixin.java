package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue.Submission;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import net.cubeonclient.hud.performance.ExperimentalVulkanTransferOrder;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Submission.class)
public abstract class ExperimentalVulkanTransferOrderMixin implements ExperimentalVulkanTransferOrder {
   @Shadow
   private boolean closed;
   @Shadow
   @Final
   private ReferenceArrayList<Object> stages;

   @Override
   public Object cubeonclient$firstStage() {
      if (!this.closed && !this.stages.isEmpty()) {
         return this.stages.get(0);
      } else {
         throw new IllegalStateException("FastPulse: no open Vulkan submission stage");
      }
   }

   @Override
   public void cubeonclient$prependTransfer(VkCommandBuffer command, VulkanQueue queue) {
      ExperimentalVulkanTransferStageAccessor first = (ExperimentalVulkanTransferStageAccessor)this.cubeonclient$firstStage();
      if (first.cubeonclient$waits().isEmpty()) {
         first.cubeonclient$commands().add(0, command);
      } else {
         Object stage = ((ExperimentalVulkanTransferOrder)queue.beginSubmit()).cubeonclient$firstStage();
         ((ExperimentalVulkanTransferStageAccessor)stage).cubeonclient$commands().add(command);
         this.stages.add(0, stage);
      }
   }
}
