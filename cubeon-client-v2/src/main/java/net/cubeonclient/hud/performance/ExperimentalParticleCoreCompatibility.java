package net.cubeonclient.hud.performance;

public final class ExperimentalParticleCoreCompatibility {
   private ExperimentalParticleCoreCompatibility() {
   }

   public static boolean mixinEnabled(String name) {
      try {
         Class<?> type = Class.forName("me.fzzyhmstrs.particle_core.PcDisable");
         Object instance = type.getField("INSTANCE").get(null);
         Object disabled = type.getMethod("getDisabledOptimizations").invoke(instance);
         return mixinEnabled(disabled, name);
      } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
         return false;
      }
   }

   public static boolean mixinEnabled(Object disabled, String name) {
      if (disabled == null) {
         return false;
      }

      try {
         Object decision = disabled.getClass().getMethod("shouldDisableMixin", String.class).invoke(disabled, "me.fzzyhmstrs.particle_core.mixins." + name);
         return Boolean.FALSE.equals(decision);
      } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
         return false;
      }
   }
}
