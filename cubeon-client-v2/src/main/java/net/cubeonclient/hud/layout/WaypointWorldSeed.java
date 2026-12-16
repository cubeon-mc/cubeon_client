package net.cubeonclient.hud.layout;

import java.lang.ref.WeakReference;

public final class WaypointWorldSeed {
   private static WeakReference<Object> world = new WeakReference<>(null);
   private static Long seed;
   private static String dimension;
   private static boolean freshSidebar;

   private WaypointWorldSeed() {
   }

   public static void received(Object level, long value, String where, boolean login) {
      remember(level, value, where, login);
   }

   public static void receivedWithoutSeed(Object level, String where, boolean login) {
      remember(level, null, where, login);
   }

   private static void remember(Object level, Long value, String where, boolean login) {
      boolean dimensionTravel = !login && seed != null && seed.equals(value) && dimension != null && !dimension.equals(where);
      if (login || world.get() != level && !dimensionTravel) {
         freshSidebar = false;
      }

      world = new WeakReference<>(level);
      dimension = where;
      seed = value;
   }

   public static void sidebarUpdated(Object level) {
      if (level != null && world.get() == level) {
         freshSidebar = true;
      }
   }

   public static boolean sidebarFresh(Object level) {
      return level != null && world.get() == level && freshSidebar;
   }

   public static Long forWorld(Object level) {
      return level != null && world.get() == level ? seed : null;
   }
}
