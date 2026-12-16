package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface FastPulseParticleAccessor {
   @Accessor("x")
   double cubeonclient$x();

   @Accessor("y")
   double cubeonclient$y();

   @Accessor("z")
   double cubeonclient$z();

   @Accessor("xo")
   double cubeonclient$xo();

   @Accessor("yo")
   double cubeonclient$yo();

   @Accessor("zo")
   double cubeonclient$zo();

   @Accessor("level")
   ClientLevel cubeonclient$level();
}
