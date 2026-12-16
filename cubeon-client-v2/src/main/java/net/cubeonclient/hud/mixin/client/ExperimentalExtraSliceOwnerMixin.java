package net.cubeonclient.hud.mixin.client;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.common.BaseGpuBuffer;
import net.cubeonclient.hud.performance.ExperimentalBufferSliceOwner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BaseGpuBuffer.class)
public abstract class ExperimentalExtraSliceOwnerMixin implements ExperimentalBufferSliceOwner {
   @Unique
   private GpuBufferSlice cubeonclient$slice;

   @Override
   public GpuBufferSlice cubeonclient$wholeSlice() {
      return this.cubeonclient$slice;
   }

   @Override
   public void cubeonclient$wholeSlice(GpuBufferSlice slice) {
      this.cubeonclient$slice = slice;
   }
}
