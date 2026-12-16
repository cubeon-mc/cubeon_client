package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFrameRenderer.class)
public abstract class ExperimentalExtraFrameOffsetMixin {
   @Unique
   private final Vec3[] cubeonclient$offsets = new Vec3[6];
   @Unique
   private int cubeonclient$nextOffset;

   @WrapOperation(
      method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;)Lnet/minecraft/world/phys/Vec3;",
      at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;")
   )
   private Vec3 cubeonclient$offset(double x, double y, double z, Operation<Vec3> original) {
      if (!RenderSystem.isOnRenderThread()) {
         return (Vec3)original.call(new Object[]{x, y, z});
      }

      for (Vec3 saved : this.cubeonclient$offsets) {
         if (saved != null
            && Double.doubleToRawLongBits(saved.x) == Double.doubleToRawLongBits(x)
            && Double.doubleToRawLongBits(saved.y) == Double.doubleToRawLongBits(y)
            && Double.doubleToRawLongBits(saved.z) == Double.doubleToRawLongBits(z)) {
            return saved;
         }
      }

      Vec3 result = (Vec3)original.call(new Object[]{x, y, z});
      this.cubeonclient$offsets[this.cubeonclient$nextOffset] = result;
      this.cubeonclient$nextOffset = (this.cubeonclient$nextOffset + 1) % this.cubeonclient$offsets.length;
      return result;
   }
}
