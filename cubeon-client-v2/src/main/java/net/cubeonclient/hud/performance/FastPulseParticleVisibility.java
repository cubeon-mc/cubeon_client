package net.cubeonclient.hud.performance;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

public final class FastPulseParticleVisibility {
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   public static long pointQueries;
   public static long pointCulled;
   private static final boolean ENABLED = !Boolean.getBoolean("cubeonclient.fastpulse.disableParticleSections")
      && FabricLoader.getInstance().isModLoaded("sodium")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod");
   private static final FastPulseSectionVisibility CACHE = new FastPulseSectionVisibility();
   private static Method instance;
   private static Method visible;
   private static Method ready;
   private static Method blacklisted;
   private static Method configImpl;
   private static Method async;
   private static Field culling;
   private static Object config;
   private static Class<?> blacklistType;
   private static boolean available;
   private static long bypassFrame = Long.MIN_VALUE;
   private static long failedFrame = Long.MIN_VALUE;

   private FastPulseParticleVisibility() {
   }

   public static boolean enabled() {
      long frame = FastPulseSceneClock.frame();
      if (!available || failedFrame == frame || bypassFrame == frame) {
         return false;
      }

      if (blacklistType == null) {
         return true;
      }

      try {
         Object impl = configImpl.invoke(config);
         Object mode = culling.get(impl);
         Object ticking = async.invoke(impl);
         boolean allowed = mode instanceof Supplier<?> m
            && ticking instanceof Supplier<?> t
            && m.get() instanceof Enum<?> choice
            && !choice.name().equals("NO_CULLING")
            && Boolean.FALSE.equals(t.get());
         if (!allowed) {
            bypassFrame = frame;
         }

         return allowed;
      } catch (ReflectiveOperationException | RuntimeException exception) {
         failedFrame = frame;
         return false;
      }
   }

   public static boolean visible(Object particle, double x0, double y0, double z0, double x1, double y1, double z1) {
      if (!enabled()) {
         return true;
      }

      try {
         if (blacklistType == null || blacklistType.isInstance(particle) && !(Boolean)blacklisted.invoke(particle)) {
            Object renderer = instance.invoke(null);
            FastPulseSectionVisibility.Region region = FastPulseSectionVisibility.region(x0, y0, z0, x1, y1, z1);
            return CACHE.visible(renderer, FastPulseSceneClock.frame(), region, box -> query(renderer, box));
         } else {
            return true;
         }
      } catch (ReflectiveOperationException | RuntimeException exception) {
         failedFrame = FastPulseSceneClock.frame();
         return true;
      }
   }

   public static boolean visiblePoint(Object particle, ExperimentalParticlePoint point) {
      if (point != null && enabled()) {
         try {
            if (blacklistType == null || blacklistType.isInstance(particle) && !(Boolean)blacklisted.invoke(particle)) {
               Object renderer = instance.invoke(null);
               if (renderer != null && (Boolean)ready.invoke(renderer, point.sectionX(), point.sectionY(), point.sectionZ())) {
                  boolean result = (Boolean)visible.invoke(renderer, point.x(), point.y(), point.z(), point.x(), point.y(), point.z());
                  if (DIAGNOSTICS) {
                     pointQueries++;
                     if (!result) {
                        pointCulled++;
                     }
                  }

                  return result;
               } else {
                  return true;
               }
            } else {
               return true;
            }
         } catch (ReflectiveOperationException | RuntimeException exception) {
            failedFrame = FastPulseSceneClock.frame();
            return true;
         }
      } else {
         return true;
      }
   }

   private static boolean query(Object renderer, FastPulseSectionVisibility.Region box) {
      try {
         for (int x = box.x0(); x <= box.x1(); x++) {
            for (int y = box.y0(); y <= box.y1(); y++) {
               for (int z = box.z0(); z <= box.z1(); z++) {
                  if (!(Boolean)ready.invoke(renderer, x, y, z)) {
                     return true;
                  }
               }
            }
         }

         return (Boolean)visible.invoke(
            renderer,
            box.x0() * 16.0 + 1.0,
            box.y0() * 16.0 + 1.0,
            box.z0() * 16.0 + 1.0,
            (box.x1() + 1) * 16.0 - 1.0,
            (box.y1() + 1) * 16.0 - 1.0,
            (box.z1() + 1) * 16.0 - 1.0
         );
      } catch (ReflectiveOperationException | RuntimeException exception) {
         failedFrame = FastPulseSceneClock.frame();
         return true;
      }
   }

   static {
      if (ENABLED) {
         try {
            Class<?> type = Class.forName("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer");
            instance = type.getMethod("instanceNullable");
            visible = type.getMethod("isBoxVisible", double.class, double.class, double.class, double.class, double.class, double.class);
            ready = type.getMethod("isSectionReady", int.class, int.class, int.class);
            if (FabricLoader.getInstance().isModLoaded("particle_core")) {
               blacklistType = Class.forName("me.fzzyhmstrs.particle_core.interfaces.FrustumBlacklisted");
               blacklisted = blacklistType.getMethod("particle_core_isBlacklisted");
               Class<?> pc = Class.forName("me.fzzyhmstrs.particle_core.PcConfig");
               config = pc.getField("INSTANCE").get(null);
               configImpl = pc.getMethod("getImpl");
               Class<?> impl = Class.forName("me.fzzyhmstrs.particle_core.PcConfigImpl");
               culling = impl.getDeclaredField("cullingBehavior");
               if (!culling.trySetAccessible()) {
                  throw new IllegalAccessException("Particle culling configuration");
               }

               async = impl.getMethod("getAsynchronousTicking");
            }

            available = true;
         } catch (ReflectiveOperationException | LinkageError exception) {
            available = false;
         }
      }
   }
}
