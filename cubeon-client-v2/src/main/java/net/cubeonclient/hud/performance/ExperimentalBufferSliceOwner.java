package net.cubeonclient.hud.performance;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;

public interface ExperimentalBufferSliceOwner {
   GpuBufferSlice cubeonclient$wholeSlice();

   void cubeonclient$wholeSlice(GpuBufferSlice var1);
}
