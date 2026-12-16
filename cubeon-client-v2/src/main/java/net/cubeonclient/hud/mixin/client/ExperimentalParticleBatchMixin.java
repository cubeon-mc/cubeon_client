package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.cubeonclient.hud.performance.ExperimentalParticleBatch;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(QuadParticleRenderState.class)
public class ExperimentalParticleBatchMixin {
   @Shadow
   @Final
   private Map<Layer, ?> particles;

   @WrapMethod(method = "buildLayer")
   private void cubeonclient$batch(Layer layer, VertexConsumer target, Operation<Void> original) {
      if (!ExperimentalParticleBatch.enabled()
         || !this.getClass().equals(QuadParticleRenderState.class)
         || !ExperimentalParticleBatch.build(this.particles.get(layer), target)) {
         original.call(new Object[]{layer, target});
      }
   }
}
