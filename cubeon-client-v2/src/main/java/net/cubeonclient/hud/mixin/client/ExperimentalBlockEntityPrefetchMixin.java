package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.cubeonclient.hud.performance.ExperimentalBlockEntityChecks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.tr7zw.entityculling.EntityCullingModBase", remap = false)
public abstract class ExperimentalBlockEntityPrefetchMixin {
   @Shadow
   public Set<BlockEntityType<?>> blockEntityWhitelist;
   @Unique
   private Set<BlockEntityType<?>> cubeonclient$whitelist = Set.of();
   @Unique
   private long cubeonclient$epoch = -1L;
   @Unique
   private long cubeonclient$generation;

   @Inject(method = "extractEntityData", at = @At("HEAD"))
   private void cubeonclient$inputs(CallbackInfo ci) {
      if (Minecraft.getInstance().isSameThread()) {
         long epoch = ExperimentalBlockEntityChecks.RENDERERS.get();
         if (epoch != this.cubeonclient$epoch || !this.cubeonclient$whitelist.equals(this.blockEntityWhitelist)) {
            this.cubeonclient$epoch = epoch;
            this.cubeonclient$whitelist = Set.copyOf(this.blockEntityWhitelist);
            this.cubeonclient$generation++;
         }
      }
   }

   @WrapOperation(
      method = "extractEntityData",
      at = @At(value = "INVOKE", target = "Ldev/tr7zw/entityculling/EntityCullingModBase;prefetchBlockEntityData(Ljava/util/List;Ljava/util/Map;)V")
   )
   private void cubeonclient$prefetch(@Coerce Object mod, List<Object> out, Map<BlockPos, BlockEntity> blocks, Operation<Void> original, @Local LevelChunk chunk) {
      Minecraft client = Minecraft.getInstance();
      if (client.isSameThread() && blocks.size() <= 512) {
         ExperimentalBlockEntityChecks.Slot slot = ((ExperimentalBlockEntityChecks.Owner)chunk).cubeonclient$prefetchSlot();
         BlockEntityRenderDispatcher dispatcher = client.getBlockEntityRenderDispatcher();
         if (slot.matches(mod, dispatcher, this.cubeonclient$generation, blocks)) {
            for (Object entry : slot.entries) {
               out.add(entry);
            }
         } else {
            slot.clear();
            int start = out.size();
            original.call(new Object[]{mod, out, blocks});

            for (int i = start; i < out.size(); i++) {
               if (!(out.get(i) instanceof BlockEntity block) || block.isRemoved() || !ExperimentalBlockEntityChecks.fixedBounds(dispatcher.getRenderer(block))
                  )
                {
                  return;
               }
            }

            slot.owner = mod;
            slot.dispatcher = dispatcher;
            slot.generation = this.cubeonclient$generation;
            slot.map = blocks;
            slot.size = blocks.size();
            slot.entries = out.subList(start, out.size()).toArray();
         }
      } else {
         original.call(new Object[]{mod, out, blocks});
      }
   }
}
