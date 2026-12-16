package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.mixin.client.ExperimentalParticleBufferAccessor;
import net.cubeonclient.hud.mixin.client.ExperimentalParticleStorageAccessor;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ExperimentalParticleBatch {
   private static final boolean ENABLED = Boolean.getBoolean("cubeonclient.experimental.particleBatch")
      && FabricLoader.getInstance().isModLoaded("sodium")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod")
      && ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   public static long batches;
   public static long particles;
   private static Class<?> writerType;
   private static MethodHandle push;
   private static MethodHandle intrinsics;
   private static final ExperimentalParticleVertices CODEC = new ExperimentalParticleVertices();
   private static boolean busy;
   private static boolean diagnosticBypass;

   public static void diagnosticBypass(boolean value) {
      if (DIAGNOSTICS) {
         diagnosticBypass = value;
      }
   }

   private ExperimentalParticleBatch() {
   }

   public static boolean enabled() {
      return ENABLED && writerType != null && !diagnosticBypass;
   }

   public static boolean build(Object storage, VertexConsumer target) {
      if (ENABLED
         && !diagnosticBypass
         && writerType != null
         && !busy
         && RenderSystem.isOnRenderThread()
         && target.getClass() == BufferBuilder.class
         && writerType.isInstance(target)
         && ((ExperimentalParticleBufferAccessor)target).cubeonclient$format() == DefaultVertexFormat.PARTICLE
         && storage != null
         && storage.getClass().getName().equals("net.minecraft.client.renderer.state.level.QuadParticleRenderState$Storage")) {
         ExperimentalParticleStorageAccessor stored = (ExperimentalParticleStorageAccessor)storage;
         int count = stored.cubeonclient$count();
         float[] floats = stored.cubeonclient$floats();
         int[] ints = stored.cubeonclient$ints();
         if (count >= 1 && count <= 1000000 && count * 12L <= floats.length && count * 2L <= ints.length) {
            try {
               if (!(boolean)intrinsics.invoke((VertexConsumer)target)) {
                  return false;
               }
            } catch (Throwable unavailable) {
               return false;
            }

            busy = true;

            boolean var21;
            try {
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  ByteBuffer bytes = stack.malloc(28672).order(ByteOrder.nativeOrder());

                  for (int start = 0; start < count; start += 256) {
                     int size = Math.min(256, count - start);
                     CODEC.encode(bytes, floats, ints, start, size);
                     push.invoke(
                        (VertexConsumer)target,
                        (MemoryStack)stack,
                        (long)MemoryUtil.memAddress(bytes),
                        (int)(size * 4),
                        (VertexFormat)DefaultVertexFormat.PARTICLE
                     );
                     if (DIAGNOSTICS) {
                        batches++;
                     }
                  }

                  if (DIAGNOSTICS) {
                     particles += count;
                  }

                  var21 = true;
               } catch (Throwable var17) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable var16) {
                        var17.addSuppressed(var16);
                     }
                  }

                  throw var17;
               }

               if (stack != null) {
                  stack.close();
               }
            } catch (Throwable failure) {
               throw new IllegalStateException("FastPulse experimental particle batch failed", failure);
            } finally {
               busy = false;
            }

            return var21;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static {
      if (ENABLED) {
         try {
            writerType = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter");
            Lookup lookup = MethodHandles.publicLookup();
            push = lookup.unreflect(writerType.getMethod("sodium$push", MemoryStack.class, long.class, int.class, VertexFormat.class));
            intrinsics = lookup.unreflect(writerType.getMethod("sodium$canUseIntrinsics"));
         } catch (ReflectiveOperationException | LinkageError incompatible) {
            writerType = null;
         }
      }
   }
}
