package net.cubeonclient.hud.performance;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class FrameStats {
   private static final long MINUTE_NANOS = 60000000000L;
   private static final long GAP_NANOS = 2000000000L;
   private static final long HITCH_NANOS = 50000000L;
   private static final long FREEZE_NANOS = 100000000L;
   private static final long STEP_NANOS = 250000L;
   private static final int STEPS = 400;
   private static final long ENOUGH_NANOS = 10000000000L;
   private static final int KEPT_MINUTES = 60;
   private static final int[] steps = new int[401];
   private static final ArrayDeque<FrameStats.Minute> minutes = new ArrayDeque<>();
   private static long lastFrame;
   private static long minuteStarted;
   private static long countedNanos;
   private static long worstNanos;
   private static int frames;
   private static int hitches;
   private static int freezes;
   private static long hudNanos;
   private static long pausesSeen = -1L;
   private static long pauseMillisSeen;
   private static long worldNanos;
   private static long backgroundNanos;
   private static long pausedNanos;
   private static volatile FrameStats.Minute latest;
   private static boolean broken;

   private FrameStats() {
   }

   public static void frame() {
      if (!broken) {
         try {
            count();
         } catch (RuntimeException | LinkageError failure) {
            broken = true;
         }
      }
   }

   private static void count() {
      long now = System.nanoTime();
      long last = lastFrame;
      lastFrame = now;
      if (minuteStarted == 0L) {
         minuteStarted = now;
      }

      Minecraft client = Minecraft.getInstance();
      long took = now - last;
      if (last != 0L && took > 0L && took < 2000000000L) {
         if (!client.isWindowActive()) {
            worldNanos += took;
            backgroundNanos += took;
         } else if (client.isPaused()) {
            worldNanos += took;
            pausedNanos += took;
         } else {
            worldNanos += took;
            frames++;
            countedNanos += took;
            int step = (int)(took / 250000L);
            steps[step < 400 ? step : 400]++;
            if (took >= 50000000L) {
               hitches++;
               if (took >= 100000000L) {
                  freezes++;
               }
            }

            if (took > worstNanos) {
               worstNanos = took;
            }
         }
      }

      if (now - minuteStarted >= 60000000000L) {
         close(now);
      }
   }

   public static void hud(long nanos) {
      if (nanos > 0L) {
         hudNanos += nanos;
      }
   }

   public static FrameStats.Minute latest() {
      return latest;
   }

   public static List<FrameStats.Minute> minutes() {
      return List.copyOf(minutes);
   }

   public static String endSession() {
      close(System.nanoTime());
      long total = 0L;
      long seconds = 0L;
      int low = Integer.MAX_VALUE;
      int hitch = 0;
      int freeze = 0;
      long hud = 0L;
      int pauses = 0;
      int pauseMillis = 0;
      long entities = 0L;
      int most = 0;

      for (FrameStats.Minute minute : minutes) {
         entities += minute.entities();
         most = Math.max(most, minute.players());
         hud += (long)minute.hudMicrosPerFrame() * minute.frames();
         pauses += minute.memoryPauses();
         pauseMillis += minute.memoryPauseMillis();
         total += minute.frames();
         seconds += minute.seconds();
         low = Math.min(low, minute.onePercentLowFps());
         hitch += minute.hitches50();
         freeze += minute.freezes100();
      }

      latest = null;
      lastFrame = 0L;
      minuteStarted = 0L;
      pausesSeen = -1L;
      long world = worldNanos / 1000000000L;
      long background = backgroundNanos / 1000000000L;
      long paused = pausedNanos / 1000000000L;
      int kept = minutes.size();
      worldNanos = 0L;
      backgroundNanos = 0L;
      pausedNanos = 0L;
      minutes.clear();
      String left = " s (window in background " + background + " s, paused " + paused + " s)";
      if (seconds <= 0L) {
         return world <= 0L ? null : "nothing counted in " + world + left;
      } else {
         return "average "
            + total / seconds
            + " FPS over "
            + seconds
            + " s, lowest 1% low "
            + low
            + " FPS, "
            + hitch
            + " frames over 50 ms, "
            + freeze
            + " over 100 ms, HUD "
            + (total > 0L ? hud / total : 0L)
            + " us a frame, "
            + pauses
            + " memory pauses ("
            + pauseMillis
            + " ms), about "
            + entities / kept
            + " entities, up to "
            + most
            + " players; in the world "
            + world
            + left;
      }
   }

   private static void close(long now) {
      long pauses = 0L;
      long pauseMillis = 0L;

      for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
         pauses += Math.max(0L, collector.getCollectionCount());
         pauseMillis += Math.max(0L, collector.getCollectionTime());
      }

      int newPauses = pausesSeen < 0L ? 0 : (int)Math.max(0L, pauses - pausesSeen);
      int newPauseMillis = pausesSeen < 0L ? 0 : (int)Math.max(0L, pauseMillis - pauseMillisSeen);
      pausesSeen = pauses;
      pauseMillisSeen = pauseMillis;
      if (countedNanos >= 10000000000L && frames > 0) {
         int wanted = Math.max(1, frames / 100);
         int step = 400;
         int passed = 0;

         while (step > 0) {
            passed += steps[step];
            if (passed >= wanted) {
               break;
            }

            step--;
         }

         long slowNanos = (step + 1L) * 250000L;
         ClientLevel level = Minecraft.getInstance().level;
         FrameStats.Minute minute = new FrameStats.Minute(
            System.currentTimeMillis(),
            frames,
            (int)(countedNanos / 1000000000L),
            (int)Math.round(frames * 1.0E9 / countedNanos),
            (int)(1000000000L / slowNanos),
            hitches,
            freezes,
            (int)(worstNanos / 1000000L),
            (int)(hudNanos / 1000L / frames),
            newPauses,
            newPauseMillis,
            level == null ? 0 : level.getEntityCount(),
            level == null ? 0 : level.players().size()
         );
         if (minutes.size() >= 60) {
            minutes.removeFirst();
         }

         minutes.addLast(minute);
         latest = minute;
      }

      Arrays.fill(steps, 0);
      minuteStarted = now;
      countedNanos = 0L;
      worstNanos = 0L;
      hudNanos = 0L;
      frames = 0;
      hitches = 0;
      freezes = 0;
   }

   public record Minute(
      long endedAtMillis,
      int frames,
      int seconds,
      int averageFps,
      int onePercentLowFps,
      int hitches50,
      int freezes100,
      int worstFrameMillis,
      int hudMicrosPerFrame,
      int memoryPauses,
      int memoryPauseMillis,
      int entities,
      int players
   ) {
   }
}
