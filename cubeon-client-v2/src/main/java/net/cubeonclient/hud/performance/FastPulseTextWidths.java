package net.cubeonclient.hud.performance;

import java.util.concurrent.atomic.AtomicLong;

public final class FastPulseTextWidths {
   private static final AtomicLong GENERATION = new AtomicLong();
   private static final int MAX_TEXT_LENGTH = 256;
   private final FastPulseTextWidths.Entry[] entries = new FastPulseTextWidths.Entry[512];

   public static long generation() {
      return GENERATION.get();
   }

   public static void invalidateFonts() {
      GENERATION.incrementAndGet();
   }

   public int get(String text, long generation) {
      if (text != null && text.length() <= 256) {
         FastPulseTextWidths.Entry entry = this.entries[slot(text)];
         return entry != null && entry.generation == generation && entry.text.equals(text) ? entry.width : -1;
      } else {
         return -1;
      }
   }

   public void put(String text, int width, long generation) {
      if (text != null && text.length() <= 256 && width >= 0) {
         this.entries[slot(text)] = new FastPulseTextWidths.Entry(text, width, generation);
      }
   }

   private static int slot(String text) {
      int hash = text.hashCode();
      return (hash ^ hash >>> 16) & 511;
   }

   private record Entry(String text, int width, long generation) {
   }
}
