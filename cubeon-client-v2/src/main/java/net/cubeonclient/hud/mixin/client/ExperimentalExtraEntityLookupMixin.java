package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.cubeonclient.hud.performance.ExperimentalRendererLookup;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
public abstract class ExperimentalExtraEntityLookupMixin {
   @Unique
   private final ExperimentalRendererLookup cubeonclient$lookup = new ExperimentalRendererLookup();

   @WrapOperation(
      method = {
            "getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
            "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;"
      },
      at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private Object cubeonclient$renderer(Map<?, ?> map, Object key, Operation<Object> original) {
      return key instanceof EntityType ? this.cubeonclient$lookup.get(map, key, original) : original.call(new Object[]{map, key});
   }
}
