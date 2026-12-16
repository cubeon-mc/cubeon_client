package net.cubeonclient.hud.gui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OpenWatch {
   private static final Logger LOG = LoggerFactory.getLogger("CubeOnClient-Menu");
   private static final long SLOW_MS = 30L;
   private static final int WATCHED = 40;
   private static final int MAX_LINES = 200;
   private static boolean watching;
   private static int frame;
   private static long last;
   private static int lines;

   private OpenWatch() {
   }

   public static void opened() {
      watching = true;
      frame = 0;
      last = System.nanoTime();
   }

   public static void frame(String window) {
      if (watching) {
         long now = System.nanoTime();
         long ms = (now - last) / 1000000L;
         last = now;
         frame++;
         if (ms >= 30L && lines < 200) {
            lines++;
            LOG.info("{}: frame {} of the opening came {} ms after the one before", new Object[]{window, frame, ms});
         }

         if (frame >= 40) {
            watching = false;
         }
      }
   }
}
