package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import java.util.HashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FrontendRenderPass.class)
public abstract class ExperimentalExtraTextureBindingMixin {
   @Shadow
   @Final
   protected HashMap<String, Object> uniforms;

   @WrapOperation(
      method = "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)V",
      at = @At(
         value = "NEW",
         target = "(Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)Lcom/mojang/renderpearl/util/TextureViewAndSampler;"
      )
   )
   private TextureViewAndSampler cubeonclient$pair(
      GpuTextureView view, GpuSampler sampler, Operation<TextureViewAndSampler> original, @Local(argsOnly = true) String name
   ) {
      return this.uniforms.get(name) instanceof TextureViewAndSampler pair && pair.view() == view && pair.sampler() == sampler
         ? pair
         : (TextureViewAndSampler)original.call(new Object[]{view, sampler});
   }
}
