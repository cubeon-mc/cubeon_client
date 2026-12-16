package net.cubeonclient.hud.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.state.level.QuadParticleRenderState$Storage")
public interface ExperimentalParticleStorageAccessor {
   @Accessor("floatValues")
   float[] cubeonclient$floats();

   @Accessor("intValues")
   int[] cubeonclient$ints();

   @Accessor("currentParticleIndex")
   int cubeonclient$count();
}
