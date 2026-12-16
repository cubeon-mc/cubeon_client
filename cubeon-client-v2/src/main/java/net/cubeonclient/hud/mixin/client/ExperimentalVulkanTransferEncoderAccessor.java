package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue.Submission;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VulkanCommandEncoder.class)
public interface ExperimentalVulkanTransferEncoderAccessor {
   @Accessor("submissionBuilder")
   Submission cubeonclient$submission();
}
