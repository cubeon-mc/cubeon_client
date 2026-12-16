package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import net.cubeonclient.hud.performance.ExperimentalParticleOverlap;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TrackingEmitter;
import net.minecraft.core.particles.ParticleLimit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ParticleEngine.class, priority = 200020)
public abstract class ExperimentalParticleOverlapMixin implements ExperimentalParticleOverlap.Owner {
   @Shadow
   @Final
   private Queue<TrackingEmitter> trackingEmitters;
   @Shadow
   @Final
   private Queue<Particle> particlesToAdd;
   @Shadow
   @Final
   private Map<ParticleRenderType, ParticleGroup<?>> particles;
   @Unique
   private CompletableFuture<?>[] cubeonclient$pending;
   @Unique
   private MethodHandle cubeonclient$finalizer;

   @Shadow
   protected abstract void updateCount(ParticleLimit var1, int var2);

   @Shadow
   private ParticleGroup<?> createParticleGroup(ParticleRenderType type) {
      throw new AssertionError();
   }

   @Override
   public boolean cubeonclient$particlesPending() {
      return this.cubeonclient$pending != null;
   }

   @Override
   public boolean cubeonclient$deferParticles(CompletableFuture<?>[] tasks) {
      if (!RenderSystem.isOnRenderThread() || this.cubeonclient$pending != null) {
         return false;
      }

      if (this.cubeonclient$finalizer == null) {
         try {
            Method selected = null;

            for (Method method : ParticleEngine.class.getDeclaredMethods()) {
               if (method.getName().endsWith("finalizeParticles")
                  && method.getParameterCount() == 1
                  && method.getParameterTypes()[0].getName().equals("me.fzzyhmstrs.particle_core.interfaces.TickResult$Results")) {
                  if (selected != null) {
                     return false;
                  }

                  selected = method;
               }
            }

            if (selected == null) {
               return false;
            }

            this.cubeonclient$finalizer = MethodHandles.privateLookupIn(ParticleEngine.class, MethodHandles.lookup()).unreflect(selected).bindTo(this);
         } catch (IllegalAccessException exception) {
            return false;
         }
      }

      this.cubeonclient$pending = tasks;
      return true;
   }

   @Override
   public void cubeonclient$completeParticles() {
      CompletableFuture<?>[] tasks = this.cubeonclient$pending;
      if (tasks != null) {
         this.cubeonclient$pending = null;

         try {
            CompletableFuture.allOf(tasks).join();
            synchronized (this.particles) {
               for (CompletableFuture<?> task : tasks) {
                  this.cubeonclient$finalizer.invoke((Object)task.join());
               }
            }
         } catch (Throwable failure) {
            throw new IllegalStateException("FastPulse experimental deferred particle tick failed", failure);
         }

         if (!this.trackingEmitters.isEmpty()) {
            List<TrackingEmitter> removed = new ArrayList<>();

            for (TrackingEmitter emitter : this.trackingEmitters) {
               emitter.tick();
               if (!emitter.isAlive()) {
                  removed.add(emitter);
               }
            }

            this.trackingEmitters.removeAll(removed);
         }

         Particle particle;
         while ((particle = this.particlesToAdd.poll()) != null) {
            ParticleGroup group = this.particles.computeIfAbsent(particle.getGroup(), this::createParticleGroup);
            if (!group.add(particle)) {
               particle.getParticleLimit().ifPresent(limit -> this.updateCount(limit, -1));
            }
         }
      }
   }

   @Inject(method = {"tick", "extract", "setLevel", "clearParticles"}, at = @At("HEAD"), order = 900)
   private void cubeonclient$finishBeforeUse(CallbackInfo ci) {
      this.cubeonclient$completeParticles();
   }

   @Inject(method = "countParticles", at = @At("HEAD"))
   private void cubeonclient$finishBeforeCount(CallbackInfoReturnable<String> cir) {
      this.cubeonclient$completeParticles();
   }

   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Ljava/util/Queue;isEmpty()Z"), require = 2)
   private boolean cubeonclient$deferTail(Queue<?> queue, Operation<Boolean> original) {
      return this.cubeonclient$pending != null || (Boolean)original.call(new Object[]{queue});
   }
}
