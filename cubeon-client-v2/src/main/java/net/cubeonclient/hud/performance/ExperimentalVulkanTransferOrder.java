package net.cubeonclient.hud.performance;

import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
import org.lwjgl.vulkan.VkCommandBuffer;

public interface ExperimentalVulkanTransferOrder {
   void cubeonclient$prependTransfer(VkCommandBuffer var1, VulkanQueue var2);

   Object cubeonclient$firstStage();
}
