package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.cubeonclient.hud.performance.ExperimentalCullBounds;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class ExperimentalCullBoundsMixin {
   @WrapOperation(method = "shouldRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"))
   private AABB cubeonclient$inflate(AABB box, double amount, Operation<AABB> original, @Local(argsOnly = true) Entity entity) {
      if (ExperimentalCullBounds.ENABLED && RenderSystem.isOnRenderThread() && box.getClass() == AABB.class) {
         ExperimentalCullBounds cache = ((ExperimentalCullBounds.Owner)entity).cubeonclient$cullBounds();
         AABB cached = cache.get(box, amount);
         if (cached != null) {
            return cached;
         }

         AABB result = (AABB)original.call(new Object[]{box, amount});
         cache.put(box, amount, result);
         return result;
      } else {
         return (AABB)original.call(new Object[]{box, amount});
      }
   }
}
