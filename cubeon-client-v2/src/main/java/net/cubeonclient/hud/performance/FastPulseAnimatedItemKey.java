package net.cubeonclient.hud.performance;

import java.util.List;

public final class FastPulseAnimatedItemKey {
   private FastPulseAnimatedItemKey() {
   }

   public static Object get(Object identity, Class<?> vanillaWrapper) {
      if (identity instanceof List<?> list && list.size() == 1) {
         Object key = list.getFirst();
         return key != null && key.getClass() == vanillaWrapper ? key : null;
      } else {
         return null;
      }
   }
}
