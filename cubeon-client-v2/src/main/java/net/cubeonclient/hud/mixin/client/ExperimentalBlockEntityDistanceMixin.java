package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BlockEntityRenderer.class)
public interface ExperimentalBlockEntityDistanceMixin {
   @Shadow
   int getViewDistance();

   @WrapMethod(method = "shouldRender")
   default boolean cubeonclient$distance(BlockEntity entity, Vec3 camera, Operation<Boolean> original) {
      BlockPos pos = entity.getBlockPos();
      double x = pos.getX() + 0.5 - camera.x;
      double y = pos.getY() + 0.5 - camera.y;
      double z = pos.getZ() + 0.5 - camera.z;
      double limit = this.getViewDistance();
      return x * x + y * y + z * z < limit * limit;
   }
}
