package net.cubeonclient.hud.mixin.client;

import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.NativeVulkanInitialization;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Options.class)
public class NativeVulkanInitializationMixin {
   @Inject(method = "dataFix", at = @At("RETURN"), require = 1, allow = 1)
   private void cubeonclient$initializeNewProfileBackend(CompoundTag original, CallbackInfoReturnable<CompoundTag> cir) {
      try {
         if (NativeVulkanInitialization.consume(FabricLoader.getInstance().getGameDir())) {
            ((CompoundTag)cir.getReturnValue()).putString("preferredGraphicsBackend", "\"vulkan\"");
            LoggerFactory.getLogger("CubeOnClient").info("Initialized new profile Vulkan preference after options migration");
         }
      } catch (IOException error) {
         LoggerFactory.getLogger("CubeOnClient").warn("Could not consume new-profile Vulkan initialization", error);
      }

      try {
         CompoundTag options = (CompoundTag)cir.getReturnValue();
         if (NativeVulkanInitialization.borderlessOnce(FabricLoader.getInstance().getGameDir(), options.getStringOr("preferredGraphicsBackend", ""))
            && !"false".equals(options.getStringOr("exclusiveFullscreen", ""))) {
            options.putString("exclusiveFullscreen", "false");
            LoggerFactory.getLogger("CubeOnClient").info("Vulkan: exclusive fullscreen switched to borderless once for this profile");
         }
      } catch (IOException | RuntimeException error) {
         LoggerFactory.getLogger("CubeOnClient").warn("Could not apply the Vulkan borderless default", error);
      }
   }
}
