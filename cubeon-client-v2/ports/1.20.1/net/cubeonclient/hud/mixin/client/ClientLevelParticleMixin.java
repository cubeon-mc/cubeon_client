package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.accessor.ParticleGate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public class ClientLevelParticleMixin {
   @WrapOperation(
      method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/particle/ParticleEngine;createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;"
      ),
      require = 0
   )
   private Particle cubeonclient$skipHiddenParticle(
      ParticleEngine engine, ParticleOptions options, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, Operation<Particle> original
   ) {
      if (engine instanceof ParticleGate gate) {
         boolean hidden;
         try {
            hidden = gate.cubeonclient$hides(options);
         } catch (RuntimeException unknown) {
            return (Particle)original.call(new Object[]{engine, options, x, y, z, xSpeed, ySpeed, zSpeed});
         }

         if (hidden) {
            return null;
         }

         gate.cubeonclient$letThrough(true);

         try {
            return (Particle)original.call(new Object[]{engine, options, x, y, z, xSpeed, ySpeed, zSpeed});
         } finally {
            gate.cubeonclient$letThrough(false);
         }
      } else {
         return (Particle)original.call(new Object[]{engine, options, x, y, z, xSpeed, ySpeed, zSpeed});
      }
   }
}
