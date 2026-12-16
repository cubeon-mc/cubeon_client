package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.cubeonclient.hud.performance.ExperimentalRendererLookup;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class ExperimentalExtraBlockLookupMixin {
   @Unique
   private final ExperimentalRendererLookup cubeonclient$lookup = new ExperimentalRendererLookup();

   @WrapOperation(
      method = "getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;",
      at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"),
      require = 0
   )
   private Object cubeonclient$renderer(Map<?, ?> map, Object key, Operation<Object> original) {
      return key instanceof BlockEntityType ? this.cubeonclient$lookup.get(map, key, original) : original.call(new Object[]{map, key});
   }
}
