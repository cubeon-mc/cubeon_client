package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalParticlePoint;
import net.cubeonclient.hud.performance.FastPulseParticleVisibility;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SingleQuadParticle.class)
public class FastPulseParticleSectionsMixin {
   @Unique
   private static final boolean cubeonclient$point = Boolean.getBoolean("cubeonclient.experimental.particlePoint");

   @Inject(method = "extract", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$skipHiddenQuad(QuadParticleRenderState output, Camera camera, float partialTick, CallbackInfo ci) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.isSameThread() && client.level != null) {
         if (FastPulseParticleVisibility.enabled()) {
            FastPulseParticleAccessor p = (FastPulseParticleAccessor)(Object)this;
            if (p.cubeonclient$level() == client.level) {
               if (cubeonclient$point) {
                  ExperimentalParticlePoint point = ExperimentalParticlePoint.interpolate(
                     p.cubeonclient$xo(), p.cubeonclient$yo(), p.cubeonclient$zo(), p.cubeonclient$x(), p.cubeonclient$y(), p.cubeonclient$z(), partialTick
                  );
                  if (!FastPulseParticleVisibility.visiblePoint(this, point)) {
                     ci.cancel();
                  }
               } else {
                  float size = ((SingleQuadParticle)(Object)this).getQuadSize(partialTick);
                  double radius = Math.abs(size) * Math.sqrt(2.0) + 1.0;
                  if (!FastPulseParticleVisibility.visible(
                     this,
                     Math.min(p.cubeonclient$xo(), p.cubeonclient$x()) - radius,
                     Math.min(p.cubeonclient$yo(), p.cubeonclient$y()) - radius,
                     Math.min(p.cubeonclient$zo(), p.cubeonclient$z()) - radius,
                     Math.max(p.cubeonclient$xo(), p.cubeonclient$x()) + radius,
                     Math.max(p.cubeonclient$yo(), p.cubeonclient$y()) + radius,
                     Math.max(p.cubeonclient$zo(), p.cubeonclient$z()) + radius
                  )) {
                     ci.cancel();
                  }
               }
            }
         }
      }
   }
}
