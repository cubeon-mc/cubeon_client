package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Particle.class, priority = 200010)
public abstract class ExperimentalParticleLightReadMixin {
   @Unique
   private static final boolean cubeonclient$lightRead = Boolean.getBoolean("cubeonclient.experimental.particleLightRead");

   @WrapOperation(
      method = "particle_core_tickLightUpdate",
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/concurrent/ConcurrentHashMap;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"
      ),
      remap = false,
      require = 1
   )
   private <K, V> V cubeonclient$readLight(ConcurrentHashMap<K, V> cache, K position, Function<? super K, ? extends V> lookup, Operation<V> original) {
      if (cubeonclient$lightRead) {
         V value = cache.get(position);
         if (value != null) {
            return value;
         }
      }

      return (V)original.call(new Object[]{cache, position, lookup});
   }
}
