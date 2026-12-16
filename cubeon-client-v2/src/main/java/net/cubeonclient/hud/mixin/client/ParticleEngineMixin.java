package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Random;
import net.cubeonclient.hud.accessor.ParticleGate;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.Particles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin implements ParticleGate {
   @Unique
   private static final Random cubeonclient_random = new Random();
   @Unique
   private static final ThreadLocal<Boolean> cubeonclient_isSpawningExtra = ThreadLocal.withInitial(() -> false);
   @Unique
   private int cubeonclient$letThrough;

   @Override
   public boolean cubeonclient$hides(ParticleOptions options) {
      Particles module = activeModule();
      return module != null && this.hidesParticle(module, options.getType(), true);
   }

   @Override
   public void cubeonclient$letThrough(boolean making) {
      this.cubeonclient$letThrough = Math.max(0, this.cubeonclient$letThrough + (making ? 1 : -1));
   }

   @WrapOperation(
      method = "createParticle",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;add(Lnet/minecraft/client/particle/Particle;)V")
   )
   private void onAddParticle(
      ParticleEngine engine,
      Particle particle,
      Operation<Void> original,
      ParticleOptions particleData,
      double x,
      double y,
      double z,
      double xSpeed,
      double ySpeed,
      double zSpeed
   ) {
      Particles module = activeModule();
      if (module != null && this.hidesParticle(module, particleData.getType(), this.cubeonclient$letThrough == 0)) {
         particle.remove();
      } else {
         original.call(new Object[]{engine, particle});
      }
   }

   @Inject(method = "createParticle", at = @At("RETURN"))
   private <T extends ParticleOptions> void afterCreateParticle(
      T particleData, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, CallbackInfoReturnable<Particle> cir
   ) {
      Particle particle = (Particle)cir.getReturnValue();
      if (particle != null && particle.isAlive()) {
         Particles module = activeModule();
         if (module != null) {
            if (!cubeonclient_isSpawningExtra.get()) {
               ParticleType<?> type = particleData.getType();
               if (module.useCustomCritColor() && (type == ParticleTypes.CRIT || type == ParticleTypes.DAMAGE_INDICATOR)) {
                  int color = module.getCritColor();
                  float r = (color >> 16 & 0xFF) / 255.0F;
                  float g = (color >> 8 & 0xFF) / 255.0F;
                  float b = (color & 0xFF) / 255.0F;
                  if (particle instanceof SingleQuadParticle singleQuadParticle) {
                     singleQuadParticle.setColor(r, g, b);
                  }
               }

               float multiplier = module.getMultiplier();
               if (multiplier > 1.0F && type != ParticleTypes.FIREWORK && type != ParticleTypes.FLASH) {
                  float extra = multiplier - 1.0F;
                  int extraCount = (int)extra;
                  if (cubeonclient_random.nextFloat() < extra - extraCount) {
                     extraCount++;
                  }

                  cubeonclient_isSpawningExtra.set(true);

                  try {
                     ParticleEngine engine = (ParticleEngine)(Object)this;

                     for (int i = 0; i < extraCount; i++) {
                        double offsetX = (cubeonclient_random.nextDouble() - 0.5) * 0.3;
                        double offsetY = (cubeonclient_random.nextDouble() - 0.5) * 0.3;
                        double offsetZ = (cubeonclient_random.nextDouble() - 0.5) * 0.3;
                        double velOffsetX = (cubeonclient_random.nextDouble() - 0.5) * 0.1;
                        double velOffsetY = (cubeonclient_random.nextDouble() - 0.5) * 0.1;
                        double velOffsetZ = (cubeonclient_random.nextDouble() - 0.5) * 0.1;
                        engine.createParticle(
                           particleData, x + offsetX, y + offsetY, z + offsetZ, xSpeed + velOffsetX, ySpeed + velOffsetY, zSpeed + velOffsetZ
                        );
                     }
                  } finally {
                     cubeonclient_isSpawningExtra.set(false);
                  }
               }
            }
         }
      }
   }

   @Unique
   private static Particles activeModule() {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm == null) {
         return null;
      }

      Particles module = mm.getModule(Particles.class);
      return module != null && module.isEnabled() ? module : null;
   }

   @Unique
   private boolean hidesParticle(Particles module, ParticleType<?> type, boolean roll) {
      float multiplier = module.getMultiplier();
      return roll && multiplier < 1.0F && !cubeonclient_isSpawningExtra.get() && cubeonclient_random.nextFloat() > multiplier
         ? true
         : this.shouldBlockParticle(module, type);
   }

   @Unique
   private boolean shouldBlockParticle(Particles module, ParticleType<?> type) {
      if (type == ParticleTypes.CRIT || type == ParticleTypes.DAMAGE_INDICATOR) {
         return !module.shouldShowCriticals();
      } else if (type == ParticleTypes.ENCHANTED_HIT) {
         return !module.shouldShowEnchanted();
      } else if (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER) {
         return !module.shouldShowExplosion();
      } else if (type == ParticleTypes.EFFECT || type == ParticleTypes.INSTANT_EFFECT || type == ParticleTypes.ENTITY_EFFECT) {
         return !module.shouldShowPotion();
      } else if (type == ParticleTypes.FIREWORK || type == ParticleTypes.FLASH) {
         return !module.shouldShowFirework();
      } else if (type == ParticleTypes.TOTEM_OF_UNDYING) {
         return !module.shouldShowTotem();
      } else if (type == ParticleTypes.SMOKE
         || type == ParticleTypes.LARGE_SMOKE
         || type == ParticleTypes.CAMPFIRE_COSY_SMOKE
         || type == ParticleTypes.CAMPFIRE_SIGNAL_SMOKE) {
         return !module.shouldShowSmoke();
      } else if (type == ParticleTypes.FLAME || type == ParticleTypes.SOUL_FIRE_FLAME || type == ParticleTypes.SMALL_FLAME) {
         return !module.shouldShowFlame();
      } else if (type == ParticleTypes.SPLASH
         || type == ParticleTypes.FISHING
         || type == ParticleTypes.BUBBLE
         || type == ParticleTypes.BUBBLE_POP
         || type == ParticleTypes.BUBBLE_COLUMN_UP
         || type == ParticleTypes.CURRENT_DOWN) {
         return !module.shouldShowWaterSplash();
      } else {
         return type != ParticleTypes.RAIN
               && type != ParticleTypes.DRIPPING_WATER
               && type != ParticleTypes.FALLING_WATER
               && type != ParticleTypes.DRIPPING_DRIPSTONE_WATER
               && type != ParticleTypes.FALLING_DRIPSTONE_WATER
            ? false
            : !module.shouldShowWeather();
      }
   }
}
