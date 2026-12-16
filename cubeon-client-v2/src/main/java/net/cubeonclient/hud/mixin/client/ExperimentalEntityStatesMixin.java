package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.cubeonclient.hud.performance.ExperimentalEntityStates;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public abstract class ExperimentalEntityStatesMixin {
   @WrapOperation(
      method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;createRenderState()Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
      )
   )
   private EntityRenderState cubeonclient$reuse(EntityRenderer<?, ?> renderer, Operation<EntityRenderState> original, @Local(argsOnly = true) Entity entity) {
      return ExperimentalEntityStates.create(renderer, entity, () -> (EntityRenderState)original.call(new Object[]{renderer}));
   }
}
