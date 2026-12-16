package net.cubeonclient.hud.network;

import java.lang.ref.WeakReference;

public final class PingProbe {
   public static final PingProbe CLIENT = new PingProbe();
   public static final long INTERVAL = 1000000000L;
   public static final long TIMEOUT = 5000000000L;
   private WeakReference<Object> connection = new WeakReference<>(null);
   private long token = Long.MIN_VALUE;
   private boolean pending;
   private long sent;
   private long next;
   private long received;
   private long latency = -1L;

   public synchronized Long request(Object source, long now) {
      if (source != this.connection.get()) {
         this.reset();
         this.connection = new WeakReference<>(source);
         this.next = now;
      }

      if (source != null && (!this.pending || now - this.sent >= 5000000000L) && now >= this.next) {
         this.pending = true;
         this.sent = now;
         this.next = now + 1000000000L;
         return ++this.token;
      } else {
         return null;
      }
   }

   public synchronized boolean receive(Object source, long reply, long now) {
      if (source == this.connection.get() && this.pending && reply == this.token) {
         this.pending = false;
         long elapsed = now - this.sent;
         if (elapsed >= 0L && elapsed < 5000000000L) {
            this.latency = Math.round(elapsed / 1000000.0);
            this.received = now;
         }

         return true;
      } else {
         return false;
      }
   }

   public synchronized long value(Object source, long now) {
      return source != null && source == this.connection.get() && this.latency >= 0L && now >= this.received && now - this.received < 5000000000L
         ? this.latency
         : -1L;
   }

   public synchronized void reset() {
      this.connection.clear();
      this.pending = false;
      this.latency = -1L;
      this.next = 0L;
   }

   public synchronized boolean owns(long reply) {
      return reply > Long.MIN_VALUE && reply <= this.token;
   }
}
