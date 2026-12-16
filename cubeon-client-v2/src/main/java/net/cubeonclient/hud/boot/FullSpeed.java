package net.cubeonclient.hud.boot;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import java.util.Locale;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class FullSpeed implements PreLaunchEntrypoint {
   private static final int POWER_THROTTLING = 4;
   private static final int VERSION = 1;
   private static final int EXECUTION_SPEED = 1;
   private static volatile boolean on;
   private static volatile boolean handedBack;
   private static volatile String outcome = "full speed while loading: not asked for";

   public void onPreLaunch() {
      if (ask(1)) {
         on = true;
         outcome = "full speed while loading: on since the game started";
      }
   }

   public static boolean handBack(boolean loaded) {
      if (loaded && !handedBack) {
         handedBack = true;
         if (!on) {
            return false;
         }

         on = false;
         if (ask(0)) {
            outcome = "loading is done: Windows decides the game's speed again";
         }

         return true;
      } else {
         return false;
      }
   }

   public static String outcome() {
      return outcome;
   }

   private static boolean ask(int control) {
      if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
         outcome = "full speed while loading: only on Windows";
         return false;
      }

      try {
         Function set = Function.getFunction("kernel32", "SetProcessInformation", 63);
         Memory state = new Memory(12L);
         state.setInt(0L, 1);
         state.setInt(4L, control);
         state.setInt(8L, 0);
         if (set.invokeInt(new Object[]{new Pointer(-1L), 4, state, 12}) != 0) {
            return true;
         }

         outcome = "full speed while loading: Windows said no";
      } catch (Throwable unavailable) {
         outcome = "full speed while loading: not possible here (" + unavailable + ")";
      }

      return false;
   }
}
