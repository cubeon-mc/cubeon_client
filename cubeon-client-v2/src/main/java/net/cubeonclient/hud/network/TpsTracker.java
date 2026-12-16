package net.cubeonclient.hud.network;

import java.lang.ref.WeakReference;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class TpsTracker {
   public static final TpsTracker SERVER = new TpsTracker();
   public static final long STALE_NANOS = 10000000000L;
   private static final int WINDOW = 3;
   private WeakReference<Object> connection = new WeakReference<>(null);
   private long ticks;
   private long received;
   private double estimate = Double.NaN;
   private final long[] windowTicks = new long[3];
   private final long[] windowNanos = new long[3];
   private int windowCount;
   private int windowNext;
   private boolean paused;
   private final DecimalFormat format = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT));

   public synchronized String text(Object source) {
      double tps = this.smoothed(source, System.nanoTime());
      return Double.isNaN(tps) ? "-- TPS" : this.format.format(tps) + " TPS";
   }

   public synchronized void sample(Object source, long gameTime, long now) {
      if (!this.paused) {
         long elapsed = now - this.received;
         long advanced = gameTime - this.ticks;
         if (source != this.connection.get() || advanced != 0L || elapsed < 0L || elapsed > 10000000000L) {
            if (source == this.connection.get() && elapsed > 0L && elapsed <= 10000000000L && advanced > 0L) {
               this.estimate = Math.max(0.0, Math.min(20.0, advanced * 1.0E9 / elapsed));
               this.windowTicks[this.windowNext] = advanced;
               this.windowNanos[this.windowNext] = elapsed;
               this.windowNext = (this.windowNext + 1) % 3;
               if (this.windowCount < 3) {
                  this.windowCount++;
               }
            } else {
               this.estimate = Double.NaN;
               this.windowCount = 0;
               this.windowNext = 0;
            }

            this.connection = new WeakReference<>(source);
            this.ticks = gameTime;
            this.received = now;
         }
      }
   }

   public synchronized double value(Object source, long now) {
      if (source == null || source != this.connection.get() || now < this.received || now - this.received > 10000000000L) {
         this.reset();
      }

      return this.estimate;
   }

   public synchronized double smoothed(Object source, long now) {
      if (!Double.isNaN(this.value(source, now)) && this.windowCount != 0) {
         long totalTicks = 0L;
         long totalNanos = 0L;

         for (int i = 0; i < this.windowCount; i++) {
            totalTicks += this.windowTicks[i];
            totalNanos += this.windowNanos[i];
         }

         return totalNanos <= 0L ? Double.NaN : Math.max(0.0, Math.min(20.0, totalTicks * 1.0E9 / totalNanos));
      } else {
         return Double.NaN;
      }
   }

   public synchronized void reset() {
      this.connection.clear();
      this.ticks = 0L;
      this.received = 0L;
      this.estimate = Double.NaN;
      this.windowCount = 0;
      this.windowNext = 0;
   }

   public synchronized void setPaused(boolean value) {
      if (this.paused != value) {
         this.reset();
         this.paused = value;
      }
   }
}
