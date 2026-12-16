package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.cubeonclient.hud.performance.ExperimentalBufferSliceOwner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GpuBuffer.class)
public interface ExperimentalExtraSliceMixin {
   @WrapOperation(
      method = "slice()Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;",
      at = @At(value = "NEW", target = "com/mojang/renderpearl/api/buffers/GpuBufferSlice")
   )
   private GpuBufferSlice cubeonclient$slice(GpuBuffer buffer, long offset, long length, Operation<GpuBufferSlice> original) {
      if (RenderSystem.isOnRenderThread() && !buffer.isClosed() && buffer instanceof ExperimentalBufferSliceOwner owner) {
         GpuBufferSlice saved = owner.cubeonclient$wholeSlice();
         if (saved != null && saved.buffer() == buffer && saved.offset() == offset && saved.length() == length) {
            return saved;
         }

         GpuBufferSlice result = (GpuBufferSlice)original.call(new Object[]{buffer, offset, length});
         owner.cubeonclient$wholeSlice(result);
         return result;
      } else {
         return (GpuBufferSlice)original.call(new Object[]{buffer, offset, length});
      }
   }
}
