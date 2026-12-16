package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectionMatrixBuffer.class)
public abstract class ExperimentalExtraProjectionMixin {
   @Unique
   private GpuBuffer cubeonclient$destination;
   @Unique
   private long cubeonclient$offset;
   @Unique
   private long cubeonclient$length;
   @Unique
   private byte[] cubeonclient$bytes;

   @WrapOperation(
      method = "writeBuffer",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;writeToBuffer(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Ljava/nio/ByteBuffer;)V"
      )
   )
   private void cubeonclient$upload(CommandEncoder encoder, GpuBufferSlice destination, ByteBuffer bytes, Operation<Void> original) {
      int size = bytes.remaining();
      if (RenderSystem.isOnRenderThread() && size <= 256 && !destination.buffer().isClosed()) {
         byte[] saved = this.cubeonclient$bytes;
         boolean equal = saved != null
            && saved.length == size
            && destination.buffer() == this.cubeonclient$destination
            && destination.offset() == this.cubeonclient$offset
            && destination.length() == this.cubeonclient$length;

         for (int i = 0; equal && i < size; i++) {
            equal = saved[i] == bytes.get(bytes.position() + i);
         }

         if (!equal) {
            byte[] snapshot = saved != null && saved.length == size ? saved : new byte[size];

            for (int i = 0; i < size; i++) {
               snapshot[i] = bytes.get(bytes.position() + i);
            }

            this.cubeonclient$bytes = null;
            original.call(new Object[]{encoder, destination, bytes});
            this.cubeonclient$bytes = snapshot;
            this.cubeonclient$destination = destination.buffer();
            this.cubeonclient$offset = destination.offset();
            this.cubeonclient$length = destination.length();
         }
      } else {
         this.cubeonclient$bytes = null;
         this.cubeonclient$destination = null;
         original.call(new Object[]{encoder, destination, bytes});
      }
   }
}
