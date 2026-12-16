package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.cubeonclient.hud.performance.ExperimentalParticleAir;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Particle.class)
public abstract class ExperimentalParticleAirMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.particleAir");
   @Unique
   private static final Class<?> cubeonclient$positionContext = CollisionContext.positionContext(0.0).getClass();

   @WrapOperation(
      method = "move",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 cubeonclient$emptyRegion(CollisionContext context, Vec3 movement, AABB box, Level level, List<VoxelShape> colliders, Operation<Vec3> original) {
      return cubeonclient$enabled
            && colliders.isEmpty()
            && level instanceof ClientLevel client
            && context.getClass() == cubeonclient$positionContext
            && ExperimentalParticleAir.empty(client, box, movement)
         ? movement
         : (Vec3)original.call(new Object[]{context, movement, box, level, colliders});
   }
}
