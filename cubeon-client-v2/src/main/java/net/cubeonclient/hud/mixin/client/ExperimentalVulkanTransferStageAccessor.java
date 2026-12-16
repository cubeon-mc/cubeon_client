package net.cubeonclient.hud.mixin.client;

import java.util.List;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.mojang.renderpearl.backend.vulkan.VulkanQueue$Submission$SubmitStage")
public interface ExperimentalVulkanTransferStageAccessor {
   @Accessor("waits")
   List<?> cubeonclient$waits();

   @Accessor("commandBuffers")
   List<VkCommandBuffer> cubeonclient$commands();
}
