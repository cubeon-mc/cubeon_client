package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.cubeonclient.hud.performance.ExperimentalBlockEntityChecks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class ExperimentalBlockEntityChunkMixin implements ExperimentalBlockEntityChecks.Owner {
   @Unique
   private ExperimentalBlockEntityChecks.Slot cubeonclient$prefetch;

   @Override
   public ExperimentalBlockEntityChecks.Slot cubeonclient$prefetchSlot() {
      if (this.cubeonclient$prefetch == null) {
         this.cubeonclient$prefetch = new ExperimentalBlockEntityChecks.Slot();
      }

      return this.cubeonclient$prefetch;
   }

   @Override
   public void cubeonclient$invalidatePrefetch() {
      if (this.cubeonclient$prefetch != null) {
         this.cubeonclient$prefetch.clear();
      }
   }

   @Inject(method = {"setBlockEntity", "removeBlockEntity", "clearAllBlockEntities"}, at = @At("HEAD"))
   private void cubeonclient$changed(CallbackInfo ci) {
      this.cubeonclient$invalidatePrefetch();
   }

   @Inject(method = "setBlockState", at = @At("HEAD"))
   private void cubeonclient$blockChanged(CallbackInfoReturnable<BlockState> cir) {
      this.cubeonclient$invalidatePrefetch();
   }

   @WrapOperation(
      method = "getBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/chunk/LevelChunk$EntityCreationType;)Lnet/minecraft/world/level/block/entity/BlockEntity;",
      at = @At(value = "INVOKE", target = "Ljava/util/Map;remove(Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private Object cubeonclient$removed(Map<?, ?> map, Object key, Operation<Object> original) {
      Object removed = original.call(new Object[]{map, key});
      if (removed != null) {
         this.cubeonclient$invalidatePrefetch();
      }

      return removed;
   }
}
