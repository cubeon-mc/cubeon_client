package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.FrustumIntersection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Frustum.class)
public class ExperimentalFrustumMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.frustumBoolean");
   @Shadow
   @Final
   private FrustumIntersection intersection;
   @Shadow
   private double camX;
   @Shadow
   private double camY;
   @Shadow
   private double camZ;

   @WrapOperation(method = "isVisible", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;cubeInFrustum(DDDDDD)I"))
   private int cubeonclient$visible(Frustum frustum, double x0, double y0, double z0, double x1, double y1, double z1, Operation<Integer> original) {
      if (cubeonclient$enabled && frustum.getClass() == Frustum.class) {
         float ax = (float)(x0 - this.camX);
         float ay = (float)(y0 - this.camY);
         float az = (float)(z0 - this.camZ);
         float bx = (float)(x1 - this.camX);
         float by = (float)(y1 - this.camY);
         float bz = (float)(z1 - this.camZ);
         if (Float.isFinite(ax) && Float.isFinite(ay) && Float.isFinite(az) && Float.isFinite(bx) && Float.isFinite(by) && Float.isFinite(bz)) {
            return this.intersection.testAab(ax, ay, az, bx, by, bz) ? -1 : -3;
         } else {
            return (Integer)original.call(new Object[]{frustum, x0, y0, z0, x1, y1, z1});
         }
      } else {
         return (Integer)original.call(new Object[]{frustum, x0, y0, z0, x1, y1, z1});
      }
   }
}
