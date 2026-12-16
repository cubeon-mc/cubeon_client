package net.cubeonclient.hud.render;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;

public final class ModuleErrors {
   private static final long QUIET_NANOS = 10000000000L;
   private static final Map<String, long[]> SEEN = new HashMap<>();

   private ModuleErrors() {
   }

   public static synchronized void report(Logger logger, String module, String phase, Throwable error) {
      long now = System.nanoTime();
      String key = phase + ":" + module;
      long[] state = SEEN.get(key);
      if (state == null) {
         SEEN.put(key, new long[]{now, 0L});
         logger.error("[{}] Error in {}", new Object[]{module, phase, error});
      } else {
         state[1]++;
         if (now - state[0] >= 10000000000L) {
            logger.error("[{}] Error in {}: {} ({} more since the last report)", new Object[]{module, phase, error.toString(), state[1]});
            state[0] = now;
            state[1] = 0L;
         }
      }
   }
}
