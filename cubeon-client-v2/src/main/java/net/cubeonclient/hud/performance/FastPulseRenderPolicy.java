package net.cubeonclient.hud.performance;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.IntSupplier;
import net.fabricmc.loader.api.FabricLoader;

public final class FastPulseRenderPolicy {
   private static final IntSupplier POLICY = discover();

   private FastPulseRenderPolicy() {
   }

   public static int snapshot() {
      return POLICY.getAsInt();
   }

   private static IntSupplier discover() {
      if (!FabricLoader.getInstance().isModLoaded("sciophobia")) {
         return () -> 0;
      }

      try {
         Class<?> type = Class.forName("dev.microcontrollers.sciophobia.config.SciophobiaConfig");
         Field config = Class.forName("dev.microcontrollers.sciophobia.Sciophobia").getField("CONFIG");
         FastPulseBooleanPolicy policy = new FastPulseBooleanPolicy(
            () -> read(config, null, null), type, new String[]{"isHidden", "isForced", "isAlternate", "isFull"}, true
         );
         return policy::snapshot;
      } catch (ReflectiveOperationException | LinkageError exception) {
         return () -> -1;
      }
   }

   private static Object read(Field field, Object handler, Method instance) {
      try {
         return instance == null ? field.get(null) : instance.invoke(handler);
      } catch (ReflectiveOperationException exception) {
         return null;
      }
   }
}
